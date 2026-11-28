package com.example.lablecturehallreservationsystem.model

/**
 * Represents the academic role of a registered system user.
 */
enum class UserRole(val displayName: String) {
    STUDENT("Student"),
    LECTURER("Lecturer"),
    COORDINATOR("Coordinator");

    companion object {
        fun fromString(value: String): UserRole =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: STUDENT
    }
}

/**
 * Categorizes bookable campus spaces into laboratories and lecture halls.
 */
enum class VenueType(val displayName: String, val shortLabel: String) {
    LAB("Computer Lab", "Lab"),
    LECTURE_HALL("Lecture Hall", "Hall");

    companion object {
        fun fromString(value: String): VenueType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LECTURE_HALL
    }
}

/**
 * Represents the booking status of a schedule slot or reservation.
 */
enum class ReservationStatus(val displayName: String) {
    CONFIRMED("Confirmed"),
    PENDING("Pending"),
    AVAILABLE("Available");

    companion object {
        fun fromString(value: String): ReservationStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CONFIRMED
    }
}

/**
 * Filter categories shown on the dashboard schedule list.
 */
enum class DashboardFilter {
    ALL,
    LABS,
    LECTURE_HALLS,
    MY_BOOKINGS,
    AVAILABLE_SLOTS
}

/**
 * Authenticated user profile stored in SQLite.
 */
data class User(
    val userId: String,
    val fullName: String,
    val email: String,
    val department: String,
    val role: UserRole,
    val passwordHash: String
)

/**
 * Physical laboratory or lecture hall resource available for reservation.
 */
data class Venue(
    val venueCode: String,
    val venueName: String,
    val venueType: VenueType,
    val building: String,
    val capacity: Int,
    val equipment: String
) {
    fun displayLabel(): String = "$venueCode — $venueName ($building)"
}

/**
 * Joined view of a reservation or scheduled course session with its venue metadata.
 */
data class Reservation(
    val id: Long,
    val venueCode: String,
    val venueName: String,
    val venueType: VenueType,
    val building: String,
    val capacity: Int,
    val equipment: String,
    val courseCode: String,
    val courseTitle: String,
    val lecturerName: String,
    val dateIso: String,
    val startTime: String,
    val endTime: String,
    val bookedByUserId: String,
    val status: ReservationStatus,
    val notes: String
) {
    val timeSlotLabel: String
        get() = "$startTime – $endTime"

    val isAvailableSlot: Boolean
        get() = status == ReservationStatus.AVAILABLE

    fun isOwnedBy(userId: String): Boolean =
        bookedByUserId.equals(userId, ignoreCase = true)

    fun equipmentList(): List<String> =
        equipment.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}
