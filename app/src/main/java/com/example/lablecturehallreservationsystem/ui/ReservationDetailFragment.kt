package com.example.lablecturehallreservationsystem.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.CalendarContract
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.lablecturehallreservationsystem.R
import com.example.lablecturehallreservationsystem.data.BookingResult
import com.example.lablecturehallreservationsystem.data.ReservationRepository
import com.example.lablecturehallreservationsystem.data.SessionManager
import com.example.lablecturehallreservationsystem.databinding.FragmentReservationDetailBinding
import com.example.lablecturehallreservationsystem.model.Reservation
import com.example.lablecturehallreservationsystem.model.ReservationStatus
import com.example.lablecturehallreservationsystem.model.UserRole
import com.example.lablecturehallreservationsystem.notifications.NotificationHelper
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Displays complete venue, equipment, and schedule details for a selected reservation,
 * and supports slot booking, cancellation, reminder notifications, and device calendar export.
 */
class ReservationDetailFragment : Fragment() {

    private var _binding: FragmentReservationDetailBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: ReservationRepository
    private lateinit var sessionManager: SessionManager
    private var currentReservation: Reservation? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val reservation = currentReservation ?: return@registerForActivityResult
        if (granted) {
            NotificationHelper.showReminderForReservation(requireContext(), reservation)
            Snackbar.make(binding.root, "Reminder notification sent!", Snackbar.LENGTH_SHORT).show()
        } else {
            Snackbar.make(
                binding.root,
                "Notification permission denied. Enable notifications in Settings to receive reminders.",
                Snackbar.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReservationDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        repository = ReservationRepository(requireContext())
        sessionManager = SessionManager(requireContext())

        val reservationId = arguments?.getLong("reservationId") ?: -1L
        if (reservationId <= 0L) {
            findNavController().navigateUp()
            return
        }

        bindReservation(reservationId)
    }

    private fun bindReservation(reservationId: Long) {
        val reservation = repository.getReservationById(reservationId)
        if (reservation == null) {
            Snackbar.make(binding.root, "Reservation not found.", Snackbar.LENGTH_SHORT).show()
            findNavController().navigateUp()
            return
        }
        currentReservation = reservation

        binding.tvDetailVenueCode.text = "${reservation.venueCode} • ${reservation.venueType.displayName}"
        binding.tvDetailCourseTitle.text = if (reservation.isAvailableSlot) {
            reservation.courseTitle
        } else {
            "${reservation.courseCode} — ${reservation.courseTitle}"
        }
        binding.tvDetailVenueName.text = "${reservation.venueName} • ${reservation.building}"
        binding.tvDetailDateTime.text = "Date: ${reservation.dateIso}   |   Time: ${reservation.timeSlotLabel}"
        binding.tvDetailLecturer.text = "Lecturer / Organizer: ${reservation.lecturerName}"
        binding.tvDetailCapacity.text = "Room Capacity: ${reservation.capacity} seats"
        binding.tvDetailBookedBy.text = if (reservation.isAvailableSlot) {
            "Booked By: Open for Reservation"
        } else {
            "Booked By: ${reservation.bookedByUserId}"
        }
        binding.tvDetailNotes.text = reservation.notes

        val (bgRes, textRes) = when (reservation.status) {
            ReservationStatus.CONFIRMED -> R.color.status_confirmed_bg to R.color.status_confirmed_text
            ReservationStatus.PENDING -> R.color.status_pending_bg to R.color.status_pending_text
            ReservationStatus.AVAILABLE -> R.color.status_available_bg to R.color.status_available_text
        }
        binding.tvDetailStatus.text = reservation.status.displayName
        binding.tvDetailStatus.setBackgroundColor(ContextCompat.getColor(requireContext(), bgRes))
        binding.tvDetailStatus.setTextColor(ContextCompat.getColor(requireContext(), textRes))

        binding.chipGroupEquipment.removeAllViews()
        reservation.equipmentList().forEach { item ->
            val chip = Chip(requireContext()).apply {
                text = item
                isClickable = false
                isCheckable = false
            }
            binding.chipGroupEquipment.addView(chip)
        }

        val currentUserId = sessionManager.currentUserId.orEmpty()
        val currentUser = repository.getUserById(currentUserId)
        val isCoordinator = currentUser?.role == UserRole.COORDINATOR

        binding.btnReserveOpenSlot.isVisible = reservation.isAvailableSlot
        binding.btnApproveBooking.isVisible = isCoordinator && reservation.status == ReservationStatus.PENDING
        binding.btnCancelReservation.isVisible =
            !reservation.isAvailableSlot && (reservation.isOwnedBy(currentUserId) || isCoordinator)

        binding.btnReserveOpenSlot.setOnClickListener { showClaimSlotDialog(reservation) }

        binding.btnApproveBooking.setOnClickListener {
            if (repository.approvePendingReservation(reservation.id)) {
                NotificationHelper.showReservationNotification(
                    context = requireContext(),
                    title = "Booking Approved: ${reservation.venueCode}",
                    body = "${reservation.courseCode} on ${reservation.dateIso} (${reservation.timeSlotLabel}) is now confirmed.",
                    notificationId = reservation.id.toInt()
                )
                Snackbar.make(binding.root, "Reservation approved!", Snackbar.LENGTH_SHORT).show()
                bindReservation(reservation.id)
            }
        }

        binding.btnCancelReservation.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Cancel Reservation")
                .setMessage("Release ${reservation.venueCode} (${reservation.timeSlotLabel}) back to open campus slots?")
                .setPositiveButton("Release Slot") { _, _ ->
                    if (repository.releaseToAvailableSlot(reservation.id)) {
                        Snackbar.make(binding.root, "Reservation cancelled and slot released.", Snackbar.LENGTH_SHORT).show()
                        bindReservation(reservation.id)
                    }
                }
                .setNegativeButton("Keep", null)
                .show()
        }

        binding.btnSetReminder.setOnClickListener { triggerReminderNotification(reservation) }
        binding.btnAddToCalendar.setOnClickListener { exportToCalendar(reservation) }
    }

    private fun showClaimSlotDialog(reservation: Reservation) {
        val currentUser = repository.getUserById(sessionManager.currentUserId.orEmpty())
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (20 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad / 2, pad, 0)
        }

        val tilCourseCode = TextInputLayout(requireContext()).apply { hint = "Course / Event Code (e.g., IIC3452)" }
        val etCourseCode = TextInputEditText(requireContext())
        tilCourseCode.addView(etCourseCode)

        val tilCourseTitle = TextInputLayout(requireContext()).apply { hint = "Session Title" }
        val etCourseTitle = TextInputEditText(requireContext())
        tilCourseTitle.addView(etCourseTitle)

        val tilNotes = TextInputLayout(requireContext()).apply { hint = "Notes (optional)" }
        val etNotes = TextInputEditText(requireContext())
        tilNotes.addView(etNotes)

        container.addView(tilCourseCode)
        container.addView(tilCourseTitle)
        container.addView(tilNotes)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Reserve ${reservation.venueCode}")
            .setMessage("${reservation.dateIso} • ${reservation.timeSlotLabel}")
            .setView(container)
            .setPositiveButton("Confirm") { _, _ ->
                val code = etCourseCode.text?.toString().orEmpty().ifBlank { "GRP-STUDY" }
                val title = etCourseTitle.text?.toString().orEmpty().ifBlank { "Reserved Lab Session" }
                val notes = etNotes.text?.toString().orEmpty()
                val organizer = currentUser?.fullName ?: sessionManager.currentUserId.orEmpty()

                when (
                    val result = repository.claimAvailableSlot(
                        reservationId = reservation.id,
                        courseCode = code,
                        courseTitle = title,
                        lecturerName = organizer,
                        bookedByUserId = sessionManager.currentUserId.orEmpty(),
                        notes = notes
                    )
                ) {
                    is BookingResult.Success -> {
                        val updated = repository.getReservationById(reservation.id)
                        if (updated != null) {
                            NotificationHelper.showReminderForReservation(requireContext(), updated)
                        }
                        Snackbar.make(binding.root, "Slot reserved successfully!", Snackbar.LENGTH_SHORT).show()
                        bindReservation(reservation.id)
                    }
                    is BookingResult.Conflict -> {
                        Snackbar.make(binding.root, "Slot already taken by ${result.conflictingCourse}.", Snackbar.LENGTH_LONG).show()
                    }
                    is BookingResult.Error -> {
                        Snackbar.make(binding.root, result.message, Snackbar.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun triggerReminderNotification(reservation: Reservation) {
        if (NotificationHelper.hasNotificationPermission(requireContext())) {
            NotificationHelper.showReminderForReservation(requireContext(), reservation)
            Snackbar.make(binding.root, "Reminder notification sent!", Snackbar.LENGTH_SHORT).show()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun exportToCalendar(reservation: Reservation) {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val beginMillis = runCatching {
            formatter.parse("${reservation.dateIso} ${reservation.startTime}")?.time
        }.getOrNull() ?: System.currentTimeMillis()
        val endMillis = runCatching {
            formatter.parse("${reservation.dateIso} ${reservation.endTime}")?.time
        }.getOrNull() ?: (beginMillis + 3_600_000L)

        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, "${reservation.courseCode}: ${reservation.courseTitle}")
            putExtra(CalendarContract.Events.EVENT_LOCATION, "${reservation.venueCode} - ${reservation.venueName}, ${reservation.building}")
            putExtra(CalendarContract.Events.DESCRIPTION, "Lecturer: ${reservation.lecturerName}\n${reservation.notes}")
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
        }

        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Snackbar.make(binding.root, "No calendar app installed on this device.", Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
