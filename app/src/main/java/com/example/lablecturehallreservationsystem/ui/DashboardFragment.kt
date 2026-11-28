package com.example.lablecturehallreservationsystem.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.example.lablecturehallreservationsystem.R
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper
import com.example.lablecturehallreservationsystem.data.ReservationRepository
import com.example.lablecturehallreservationsystem.data.SessionManager
import com.example.lablecturehallreservationsystem.databinding.FragmentDashboardBinding
import com.example.lablecturehallreservationsystem.model.DashboardFilter
import com.example.lablecturehallreservationsystem.model.ReservationStatus
import com.google.android.material.datepicker.MaterialDatePicker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Main schedule dashboard showing courses, lab/hall availability, filters, search, and 'Check' actions.
 */
class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: ReservationRepository
    private lateinit var sessionManager: SessionManager
    private lateinit var adapter: ReservationAdapter

    private var activeFilter: DashboardFilter = DashboardFilter.ALL
    private var activeDateIso: String? = null
    private var searchQuery: String = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        repository = ReservationRepository(requireContext())
        sessionManager = SessionManager(requireContext())

        val userId = sessionManager.currentUserId
        if (userId.isNullOrBlank()) {
            findNavController().navigate(R.id.action_dashboard_to_welcome)
            return
        }

        val user = repository.getUserById(userId)
        if (user != null) {
            binding.tvDashboardGreeting.text = "Welcome, ${user.fullName}"
            binding.tvDashboardUserMeta.text = "${user.userId} • ${user.role.displayName} • ${user.department}"
        } else {
            binding.tvDashboardGreeting.text = "Welcome, $userId"
            binding.tvDashboardUserMeta.text = "Campus Reservation Portal"
        }

        adapter = ReservationAdapter { reservation ->
            findNavController().navigate(
                R.id.action_dashboard_to_detail,
                Bundle().apply { putLong("reservationId", reservation.id) }
            )
        }

        val spanCount = resources.getInteger(R.integer.dashboard_columns)
        binding.rvSchedules.layoutManager = GridLayoutManager(requireContext(), spanCount)
        binding.rvSchedules.adapter = adapter

        setupSearchAndFilters()

        binding.fabNewReservation.setOnClickListener {
            findNavController().navigate(R.id.action_dashboard_to_create)
        }

        refreshScheduleList()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null && sessionManager.isLoggedIn) {
            refreshScheduleList()
        }
    }

    private fun setupSearchAndFilters() {
        binding.etSearchSchedule.doAfterTextChanged { editable ->
            searchQuery = editable?.toString().orEmpty()
            refreshScheduleList()
        }

        binding.chipGroupCategory.setOnCheckedStateChangeListener { _, checkedIds ->
            activeFilter = when (checkedIds.firstOrNull()) {
                R.id.chipLabs -> DashboardFilter.LABS
                R.id.chipHalls -> DashboardFilter.LECTURE_HALLS
                R.id.chipMine -> DashboardFilter.MY_BOOKINGS
                R.id.chipOpen -> DashboardFilter.AVAILABLE_SLOTS
                else -> DashboardFilter.ALL
            }
            refreshScheduleList()
        }

        binding.chipDateAll.setOnClickListener {
            activeDateIso = null
            binding.chipDatePick.text = getString(R.string.date_pick)
            refreshScheduleList()
        }

        binding.chipDateToday.setOnClickListener {
            activeDateIso = ReservationDbHelper.offsetDateIso(0)
            binding.chipDatePick.text = getString(R.string.date_pick)
            refreshScheduleList()
        }

        binding.chipDateTomorrow.setOnClickListener {
            activeDateIso = ReservationDbHelper.offsetDateIso(1)
            binding.chipDatePick.text = getString(R.string.date_pick)
            refreshScheduleList()
        }

        binding.chipDatePick.setOnClickListener {
            val picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Filter Schedule by Date")
                .build()
            picker.addOnPositiveButtonClickListener { millis ->
                val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val chosenDate = formatter.format(Date(millis))
                activeDateIso = chosenDate
                binding.chipDatePick.text = chosenDate
                refreshScheduleList()
            }
            picker.addOnNegativeButtonClickListener {
                if (activeDateIso == null) {
                    binding.chipDateAll.isChecked = true
                }
            }
            picker.show(parentFragmentManager, "dashboard_date_picker")
        }
    }

    private fun refreshScheduleList() {
        val userId = sessionManager.currentUserId.orEmpty()
        val allSchedules = repository.getReservations(
            filter = DashboardFilter.ALL,
            searchQuery = "",
            dateFilterIso = null,
            currentUserId = userId
        )

        binding.tvStatTotal.text = allSchedules.size.toString()
        binding.tvStatOpen.text = allSchedules.count { it.status == ReservationStatus.AVAILABLE }.toString()
        binding.tvStatMine.text = allSchedules.count { it.isOwnedBy(userId) }.toString()

        val filtered = repository.getReservations(
            filter = activeFilter,
            searchQuery = searchQuery,
            dateFilterIso = activeDateIso,
            currentUserId = userId
        )

        adapter.submitList(filtered)
        binding.rvSchedules.isVisible = filtered.isNotEmpty()
        binding.emptyStateLayout.isVisible = filtered.isEmpty()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
