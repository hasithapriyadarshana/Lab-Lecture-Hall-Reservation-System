package com.example.lablecturehallreservationsystem.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.lablecturehallreservationsystem.R
import com.example.lablecturehallreservationsystem.databinding.ItemReservationBinding
import com.example.lablecturehallreservationsystem.model.Reservation
import com.example.lablecturehallreservationsystem.model.ReservationStatus
import com.example.lablecturehallreservationsystem.model.VenueType

/**
 * RecyclerView adapter displaying lab and lecture hall schedules with a 'Check' action.
 */
class ReservationAdapter(
    private val onCheckClicked: (Reservation) -> Unit
) : ListAdapter<Reservation, ReservationAdapter.ReservationViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReservationViewHolder {
        val binding = ItemReservationBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ReservationViewHolder(binding, onCheckClicked)
    }

    override fun onBindViewHolder(holder: ReservationViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ReservationViewHolder(
        private val binding: ItemReservationBinding,
        private val onCheckClicked: (Reservation) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: Reservation) {
            val context = binding.root.context

            val iconRes = when (item.venueType) {
                VenueType.LAB -> R.drawable.ic_lab
                VenueType.LECTURE_HALL -> R.drawable.ic_lecture_hall
            }
            binding.ivVenueIcon.setImageResource(iconRes)
            binding.tvVenueBadge.text = "${item.venueCode} • ${item.venueType.displayName}"

            binding.tvCourseTitle.text = if (item.isAvailableSlot) {
                item.courseTitle
            } else {
                "${item.courseCode} — ${item.courseTitle}"
            }

            binding.tvVenueDetail.text = "${item.venueName} • ${item.building} (${item.capacity} seats)"
            binding.tvDateTime.text = "${item.dateIso} • ${item.timeSlotLabel}"
            binding.tvLecturer.text = item.lecturerName

            val (bgRes, textRes) = when (item.status) {
                ReservationStatus.CONFIRMED -> R.color.status_confirmed_bg to R.color.status_confirmed_text
                ReservationStatus.PENDING -> R.color.status_pending_bg to R.color.status_pending_text
                ReservationStatus.AVAILABLE -> R.color.status_available_bg to R.color.status_available_text
            }
            binding.tvStatusBadge.text = item.status.displayName
            binding.tvStatusBadge.setBackgroundColor(ContextCompat.getColor(context, bgRes))
            binding.tvStatusBadge.setTextColor(ContextCompat.getColor(context, textRes))

            binding.btnCheckReservation.setOnClickListener { onCheckClicked(item) }
            binding.root.setOnClickListener { onCheckClicked(item) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<Reservation>() {
        override fun areItemsTheSame(oldItem: Reservation, newItem: Reservation): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Reservation, newItem: Reservation): Boolean =
            oldItem == newItem
    }
}
