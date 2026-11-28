package com.example.lablecturehallreservationsystem.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.lablecturehallreservationsystem.data.BookingResult
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper
import com.example.lablecturehallreservationsystem.data.ReservationRepository
import com.example.lablecturehallreservationsystem.data.SessionManager
import com.example.lablecturehallreservationsystem.databinding.FragmentCreateReservationBinding
import com.example.lablecturehallreservationsystem.model.Venue
import com.example.lablecturehallreservationsystem.notifications.NotificationHelper
import com.example.lablecturehallreservationsystem.validation.AuthValidator
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Allows authenticated users to book a lab or lecture hall with date/time pickers
 * and automatic SQLite conflict detection.
 */
class CreateReservationFragment : Fragment() {

    private var _binding: FragmentCreateReservationBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: ReservationRepository
    private lateinit var sessionManager: SessionManager
    private var venues: List<Venue> = emptyList()
    private var selectedVenue: Venue? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCreateReservationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        repository = ReservationRepository(requireContext())
        sessionManager = SessionManager(requireContext())

        venues = repository.getAllVenues()
        val venueAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            venues.map { it.displayLabel() }
        )
        binding.actvVenue.setAdapter(venueAdapter)
        if (venues.isNotEmpty()) {
            selectedVenue = venues.first()
            binding.actvVenue.setText(selectedVenue?.displayLabel(), false)
        }
        binding.actvVenue.setOnItemClickListener { _, _, position, _ ->
            selectedVenue = venues[position]
        }

        val currentUser = repository.getUserById(sessionManager.currentUserId.orEmpty())
        if (currentUser != null) {
            binding.etLecturerName.setText(currentUser.fullName)
        }

        binding.etBookingDate.setText(ReservationDbHelper.offsetDateIso(0))
        binding.etStartTime.setText("10:00")
        binding.etEndTime.setText("12:00")

        binding.etBookingDate.setOnClickListener { openDatePicker() }
        binding.etStartTime.setOnClickListener { openTimePicker(isStart = true, defaultHour = 10) }
        binding.etEndTime.setOnClickListener { openTimePicker(isStart = false, defaultHour = 12) }

        binding.btnConfirmReservation.setOnClickListener { submitReservation() }
    }

    private fun openDatePicker() {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Select Reservation Date")
            .build()
        picker.addOnPositiveButtonClickListener { millis ->
            val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            binding.etBookingDate.setText(formatter.format(Date(millis)))
        }
        picker.show(parentFragmentManager, "create_booking_date")
    }

    private fun openTimePicker(isStart: Boolean, defaultHour: Int) {
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(defaultHour)
            .setMinute(0)
            .setTitleText(if (isStart) "Select Start Time" else "Select End Time")
            .build()
        picker.addOnPositiveButtonClickListener {
            val formatted = String.format(Locale.US, "%02d:%02d", picker.hour, picker.minute)
            if (isStart) {
                binding.etStartTime.setText(formatted)
            } else {
                binding.etEndTime.setText(formatted)
            }
        }
        picker.show(parentFragmentManager, if (isStart) "start_time" else "end_time")
    }

    private fun submitReservation() {
        val venueCode = selectedVenue?.venueCode.orEmpty()
        val courseCode = binding.etCourseCode.text?.toString().orEmpty()
        val courseTitle = binding.etCourseTitle.text?.toString().orEmpty()
        val lecturerName = binding.etLecturerName.text?.toString().orEmpty()
        val dateIso = binding.etBookingDate.text?.toString().orEmpty()
        val startTime = binding.etStartTime.text?.toString().orEmpty()
        val endTime = binding.etEndTime.text?.toString().orEmpty()
        val notes = binding.etBookingNotes.text?.toString().orEmpty()

        binding.tvCreateBookingError.isVisible = false

        val check = AuthValidator.validateReservationFields(
            venueCode = venueCode,
            courseCode = courseCode,
            courseTitle = courseTitle,
            lecturerName = lecturerName,
            dateIso = dateIso,
            startTime = startTime,
            endTime = endTime
        )
        if (!check.isValid) {
            binding.tvCreateBookingError.text = check.errorMessage
            binding.tvCreateBookingError.isVisible = true
            return
        }

        val currentUserId = sessionManager.currentUserId.orEmpty()
        when (
            val result = repository.createReservation(
                venueCode = venueCode,
                courseCode = courseCode,
                courseTitle = courseTitle,
                lecturerName = lecturerName,
                dateIso = dateIso,
                startTime = startTime,
                endTime = endTime,
                bookedByUserId = currentUserId,
                notes = notes
            )
        ) {
            is BookingResult.Success -> {
                NotificationHelper.showReservationNotification(
                    context = requireContext(),
                    title = "Reservation Confirmed: $venueCode",
                    body = "${courseCode.uppercase()} on $dateIso ($startTime – $endTime)",
                    notificationId = result.reservationId.toInt()
                )
                Snackbar.make(binding.root, "Reservation confirmed!", Snackbar.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }
            is BookingResult.Conflict -> {
                binding.tvCreateBookingError.text =
                    "Time conflict with ${result.conflictingCourse} (${result.timeSlot}). Choose another time or venue."
                binding.tvCreateBookingError.isVisible = true
            }
            is BookingResult.Error -> {
                binding.tvCreateBookingError.text = result.message
                binding.tvCreateBookingError.isVisible = true
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
