package com.example.lablecturehallreservationsystem.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_BOOKED_BY
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_BUILDING
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_CAPACITY
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_COURSE_CODE
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_COURSE_TITLE
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_CREATED_AT
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_DATE_ISO
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_DEPARTMENT
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_EMAIL
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_END_TIME
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_EQUIPMENT
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_FULL_NAME
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_LECTURER_NAME
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_NOTES
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_PASSWORD_HASH
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_RES_ID
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_ROLE
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_START_TIME
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_STATUS
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_USER_ID
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_VENUE_CODE
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_VENUE_NAME
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.COL_VENUE_TYPE
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.TABLE_RESERVATIONS
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.TABLE_USERS
import com.example.lablecturehallreservationsystem.data.ReservationDbHelper.Companion.TABLE_VENUES
import com.example.lablecturehallreservationsystem.model.DashboardFilter
import com.example.lablecturehallreservationsystem.model.Reservation
import com.example.lablecturehallreservationsystem.model.ReservationStatus
import com.example.lablecturehallreservationsystem.model.User
import com.example.lablecturehallreservationsystem.model.UserRole
import com.example.lablecturehallreservationsystem.model.Venue
import com.example.lablecturehallreservationsystem.model.VenueType
import com.example.lablecturehallreservationsystem.validation.PasswordHasher

/**
 * Result wrapper for authentication, registration, and password reset operations.
 */
sealed class AuthResult {
    data class Success(val user: User) : AuthResult()
    data class Failure(val message: String) : AuthResult()
}

/**
 * Result wrapper for creating or claiming a reservation.
 */
sealed class BookingResult {
    data class Success(val reservationId: Long) : BookingResult()
    data class Conflict(val conflictingCourse: String, val timeSlot: String) : BookingResult()
    data class Error(val message: String) : BookingResult()
}

/**
 * Repository encapsulating all SQLite read/write operations for users, venues, and reservations.
 */
class ReservationRepository(context: Context) {

    private val dbHelper = ReservationDbHelper(context)

    fun authenticate(rawUserId: String, rawPassword: String): AuthResult {
        val userId = rawUserId.trim().uppercase()
        val user = getUserById(userId)
            ?: return AuthResult.Failure("No account found for User ID '$userId'.")

        return if (PasswordHasher.matches(rawPassword, user.passwordHash)) {
            AuthResult.Success(user)
        } else {
            AuthResult.Failure("Incorrect password. Please try again or reset it.")
        }
    }

    fun registerUser(
        rawUserId: String,
        rawFullName: String,
        rawEmail: String,
        rawDepartment: String,
        role: UserRole,
        rawPassword: String
    ): AuthResult {
        val userId = rawUserId.trim().uppercase()
        if (getUserById(userId) != null) {
            return AuthResult.Failure("User ID '$userId' is already registered.")
        }

        val values = ContentValues().apply {
            put(COL_USER_ID, userId)
            put(COL_FULL_NAME, rawFullName.trim())
            put(COL_EMAIL, rawEmail.trim())
            put(COL_DEPARTMENT, rawDepartment.trim())
            put(COL_ROLE, role.name)
            put(COL_PASSWORD_HASH, PasswordHasher.sha256(rawPassword))
            put(COL_CREATED_AT, System.currentTimeMillis())
        }

        val inserted = dbHelper.writableDatabase.insert(TABLE_USERS, null, values)
        if (inserted == -1L) {
            return AuthResult.Failure("Unable to create account right now.")
        }

        val createdUser = getUserById(userId)
            ?: return AuthResult.Failure("Account saved, but could not be loaded.")
        return AuthResult.Success(createdUser)
    }

    fun resetPassword(rawUserId: String, rawEmail: String, newPassword: String): AuthResult {
        val userId = rawUserId.trim().uppercase()
        val user = getUserById(userId)
            ?: return AuthResult.Failure("No account found with User ID '$userId'.")

        if (!user.email.equals(rawEmail.trim(), ignoreCase = true)) {
            return AuthResult.Failure("The email address does not match our records for $userId.")
        }

        val values = ContentValues().apply {
            put(COL_PASSWORD_HASH, PasswordHasher.sha256(newPassword))
        }
        val rows = dbHelper.writableDatabase.update(
            TABLE_USERS,
            values,
            "$COL_USER_ID = ?",
            arrayOf(userId)
        )
        return if (rows > 0) {
            AuthResult.Success(user.copy(passwordHash = PasswordHasher.sha256(newPassword)))
        } else {
            AuthResult.Failure("Password reset failed. Please try again.")
        }
    }

    fun getUserById(rawUserId: String): User? {
        val userId = rawUserId.trim().uppercase()
        dbHelper.readableDatabase.query(
            TABLE_USERS,
            null,
            "$COL_USER_ID = ?",
            arrayOf(userId),
            null,
            null,
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toUser() else null
        }
    }

    fun getAllVenues(): List<Venue> {
        val venues = mutableListOf<Venue>()
        dbHelper.readableDatabase.query(
            TABLE_VENUES,
            null,
            null,
            null,
            null,
            null,
            "$COL_VENUE_TYPE ASC, $COL_VENUE_CODE ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                venues.add(cursor.toVenue())
            }
        }
        return venues
    }

    fun getReservations(
        filter: DashboardFilter,
        searchQuery: String,
        dateFilterIso: String?,
        currentUserId: String
    ): List<Reservation> {
        val all = fetchAllReservations()
        val query = searchQuery.trim().lowercase()

        return all.filter { item ->
            val matchesFilter = when (filter) {
                DashboardFilter.ALL -> true
                DashboardFilter.LABS -> item.venueType == VenueType.LAB
                DashboardFilter.LECTURE_HALLS -> item.venueType == VenueType.LECTURE_HALL
                DashboardFilter.MY_BOOKINGS -> item.isOwnedBy(currentUserId)
                DashboardFilter.AVAILABLE_SLOTS -> item.status == ReservationStatus.AVAILABLE
            }
            val matchesDate = dateFilterIso.isNullOrBlank() || item.dateIso == dateFilterIso
            val matchesSearch = query.isEmpty() ||
                item.courseCode.lowercase().contains(query) ||
                item.courseTitle.lowercase().contains(query) ||
                item.venueName.lowercase().contains(query) ||
                item.venueCode.lowercase().contains(query) ||
                item.lecturerName.lowercase().contains(query) ||
                item.building.lowercase().contains(query)

            matchesFilter && matchesDate && matchesSearch
        }
    }

    fun getReservationById(id: Long): Reservation? {
        val sql = baseJoinQuery("r.$COL_RES_ID = ?")
        dbHelper.readableDatabase.rawQuery(sql, arrayOf(id.toString())).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toReservation() else null
        }
    }

    fun createReservation(
        venueCode: String,
        courseCode: String,
        courseTitle: String,
        lecturerName: String,
        dateIso: String,
        startTime: String,
        endTime: String,
        bookedByUserId: String,
        notes: String
    ): BookingResult {
        val conflict = findOverlappingReservation(venueCode, dateIso, startTime, endTime, excludeId = null)
        if (conflict != null) {
            return BookingResult.Conflict(
                conflictingCourse = "${conflict.courseCode} (${conflict.courseTitle})",
                timeSlot = conflict.timeSlotLabel
            )
        }

        val values = ContentValues().apply {
            put(COL_VENUE_CODE, venueCode)
            put(COL_COURSE_CODE, courseCode.trim().uppercase())
            put(COL_COURSE_TITLE, courseTitle.trim())
            put(COL_LECTURER_NAME, lecturerName.trim())
            put(COL_DATE_ISO, dateIso.trim())
            put(COL_START_TIME, startTime.trim())
            put(COL_END_TIME, endTime.trim())
            put(COL_BOOKED_BY, bookedByUserId.trim().uppercase())
            put(COL_STATUS, ReservationStatus.CONFIRMED.name)
            put(COL_NOTES, notes.trim().ifEmpty { "Reserved via CampusSpace mobile app." })
        }

        val id = dbHelper.writableDatabase.insert(TABLE_RESERVATIONS, null, values)
        return if (id != -1L) {
            BookingResult.Success(id)
        } else {
            BookingResult.Error("Could not save reservation to database.")
        }
    }

    fun claimAvailableSlot(
        reservationId: Long,
        courseCode: String,
        courseTitle: String,
        lecturerName: String,
        bookedByUserId: String,
        notes: String
    ): BookingResult {
        val existing = getReservationById(reservationId)
            ?: return BookingResult.Error("Schedule slot no longer exists.")

        if (!existing.isAvailableSlot) {
            return BookingResult.Conflict(
                conflictingCourse = existing.courseCode,
                timeSlot = existing.timeSlotLabel
            )
        }

        val values = ContentValues().apply {
            put(COL_COURSE_CODE, courseCode.trim().uppercase())
            put(COL_COURSE_TITLE, courseTitle.trim())
            put(COL_LECTURER_NAME, lecturerName.trim())
            put(COL_BOOKED_BY, bookedByUserId.trim().uppercase())
            put(COL_STATUS, ReservationStatus.CONFIRMED.name)
            put(COL_NOTES, notes.trim().ifEmpty { "Booked from open campus slot." })
        }

        val updated = dbHelper.writableDatabase.update(
            TABLE_RESERVATIONS,
            values,
            "$COL_RES_ID = ?",
            arrayOf(reservationId.toString())
        )
        return if (updated > 0) {
            BookingResult.Success(reservationId)
        } else {
            BookingResult.Error("Failed to confirm slot reservation.")
        }
    }

    fun releaseToAvailableSlot(reservationId: Long): Boolean {
        val values = ContentValues().apply {
            put(COL_COURSE_CODE, "OPEN-SLOT")
            put(COL_COURSE_TITLE, "Open Slot — Available for Booking")
            put(COL_LECTURER_NAME, "Available for Reservation")
            put(COL_BOOKED_BY, "SYSTEM")
            put(COL_STATUS, ReservationStatus.AVAILABLE.name)
            put(COL_NOTES, "Released back to open schedule pool.")
        }
        return dbHelper.writableDatabase.update(
            TABLE_RESERVATIONS,
            values,
            "$COL_RES_ID = ?",
            arrayOf(reservationId.toString())
        ) > 0
    }

    fun approvePendingReservation(reservationId: Long): Boolean {
        val values = ContentValues().apply {
            put(COL_STATUS, ReservationStatus.CONFIRMED.name)
        }
        return dbHelper.writableDatabase.update(
            TABLE_RESERVATIONS,
            values,
            "$COL_RES_ID = ?",
            arrayOf(reservationId.toString())
        ) > 0
    }

    private fun fetchAllReservations(): List<Reservation> {
        val list = mutableListOf<Reservation>()
        dbHelper.readableDatabase.rawQuery(baseJoinQuery(null), null).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toReservation())
            }
        }
        return list
    }

    private fun findOverlappingReservation(
        venueCode: String,
        dateIso: String,
        startTime: String,
        endTime: String,
        excludeId: Long?
    ): Reservation? {
        val existingForVenueAndDate = fetchAllReservations().filter {
            it.venueCode == venueCode &&
                it.dateIso == dateIso &&
                it.status != ReservationStatus.AVAILABLE &&
                it.id != excludeId
        }
        // Two intervals [s1, e1) and [s2, e2) overlap when s1 < e2 && s2 < e1.
        return existingForVenueAndDate.firstOrNull { other ->
            startTime < other.endTime && other.startTime < endTime
        }
    }

    private fun baseJoinQuery(whereClause: String?): String {
        val where = if (whereClause.isNullOrBlank()) "" else "WHERE $whereClause"
        return """
            SELECT
                r.$COL_RES_ID,
                r.$COL_VENUE_CODE,
                v.$COL_VENUE_NAME,
                v.$COL_VENUE_TYPE,
                v.$COL_BUILDING,
                v.$COL_CAPACITY,
                v.$COL_EQUIPMENT,
                r.$COL_COURSE_CODE,
                r.$COL_COURSE_TITLE,
                r.$COL_LECTURER_NAME,
                r.$COL_DATE_ISO,
                r.$COL_START_TIME,
                r.$COL_END_TIME,
                r.$COL_BOOKED_BY,
                r.$COL_STATUS,
                r.$COL_NOTES
            FROM $TABLE_RESERVATIONS r
            INNER JOIN $TABLE_VENUES v ON r.$COL_VENUE_CODE = v.$COL_VENUE_CODE
            $where
            ORDER BY r.$COL_DATE_ISO ASC, r.$COL_START_TIME ASC
        """.trimIndent()
    }

    private fun Cursor.toUser(): User = User(
        userId = getString(getColumnIndexOrThrow(COL_USER_ID)),
        fullName = getString(getColumnIndexOrThrow(COL_FULL_NAME)),
        email = getString(getColumnIndexOrThrow(COL_EMAIL)),
        department = getString(getColumnIndexOrThrow(COL_DEPARTMENT)),
        role = UserRole.fromString(getString(getColumnIndexOrThrow(COL_ROLE))),
        passwordHash = getString(getColumnIndexOrThrow(COL_PASSWORD_HASH))
    )

    private fun Cursor.toVenue(): Venue = Venue(
        venueCode = getString(getColumnIndexOrThrow(COL_VENUE_CODE)),
        venueName = getString(getColumnIndexOrThrow(COL_VENUE_NAME)),
        venueType = VenueType.fromString(getString(getColumnIndexOrThrow(COL_VENUE_TYPE))),
        building = getString(getColumnIndexOrThrow(COL_BUILDING)),
        capacity = getInt(getColumnIndexOrThrow(COL_CAPACITY)),
        equipment = getString(getColumnIndexOrThrow(COL_EQUIPMENT))
    )

    private fun Cursor.toReservation(): Reservation = Reservation(
        id = getLong(getColumnIndexOrThrow(COL_RES_ID)),
        venueCode = getString(getColumnIndexOrThrow(COL_VENUE_CODE)),
        venueName = getString(getColumnIndexOrThrow(COL_VENUE_NAME)),
        venueType = VenueType.fromString(getString(getColumnIndexOrThrow(COL_VENUE_TYPE))),
        building = getString(getColumnIndexOrThrow(COL_BUILDING)),
        capacity = getInt(getColumnIndexOrThrow(COL_CAPACITY)),
        equipment = getString(getColumnIndexOrThrow(COL_EQUIPMENT)),
        courseCode = getString(getColumnIndexOrThrow(COL_COURSE_CODE)),
        courseTitle = getString(getColumnIndexOrThrow(COL_COURSE_TITLE)),
        lecturerName = getString(getColumnIndexOrThrow(COL_LECTURER_NAME)),
        dateIso = getString(getColumnIndexOrThrow(COL_DATE_ISO)),
        startTime = getString(getColumnIndexOrThrow(COL_START_TIME)),
        endTime = getString(getColumnIndexOrThrow(COL_END_TIME)),
        bookedByUserId = getString(getColumnIndexOrThrow(COL_BOOKED_BY)),
        status = ReservationStatus.fromString(getString(getColumnIndexOrThrow(COL_STATUS))),
        notes = getString(getColumnIndexOrThrow(COL_NOTES))
    )
}
