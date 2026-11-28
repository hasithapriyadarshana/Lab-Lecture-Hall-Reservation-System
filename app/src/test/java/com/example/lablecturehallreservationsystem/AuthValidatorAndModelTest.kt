package com.example.lablecturehallreservationsystem

import com.example.lablecturehallreservationsystem.model.Reservation
import com.example.lablecturehallreservationsystem.model.ReservationStatus
import com.example.lablecturehallreservationsystem.model.UserRole
import com.example.lablecturehallreservationsystem.model.VenueType
import com.example.lablecturehallreservationsystem.validation.AuthValidator
import com.example.lablecturehallreservationsystem.validation.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for authentication validation, password hashing, and domain model helpers.
 */
class AuthValidatorAndModelTest {

    @Test
    fun `valid user ids pass validation`() {
        assertTrue(AuthValidator.validateUserId("STU202401").isValid)
        assertTrue(AuthValidator.validateUserId("lec.1001").isValid)
        assertTrue(AuthValidator.validateUserId("ADM_001").isValid)
    }

    @Test
    fun `invalid user ids are rejected with messages`() {
        assertFalse(AuthValidator.validateUserId("").isValid)
        assertFalse(AuthValidator.validateUserId("ab1").isValid)
        assertFalse(AuthValidator.validateUserId("STU 2024").isValid)
        assertFalse(AuthValidator.validateUserId("STU@2024").isValid)
    }

    @Test
    fun `password and confirmation rules enforce minimum length and equality`() {
        assertFalse(AuthValidator.validatePassword("").isValid)
        assertFalse(AuthValidator.validatePassword("12345").isValid)
        assertTrue(AuthValidator.validatePassword("pass123").isValid)

        assertTrue(AuthValidator.validatePasswordConfirmation("pass123", "pass123").isValid)
        assertFalse(AuthValidator.validatePasswordConfirmation("pass123", "pass124").isValid)
    }

    @Test
    fun `email validation accepts university emails and rejects malformed ones`() {
        assertTrue(AuthValidator.validateEmail("stu202401@university.edu").isValid)
        assertFalse(AuthValidator.validateEmail("not-an-email").isValid)
        assertFalse(AuthValidator.validateEmail("").isValid)
    }

    @Test
    fun `reservation validation rejects end time earlier than or equal to start time`() {
        assertFalse(
            AuthValidator.validateReservationFields(
                venueCode = "LAB-A1",
                courseCode = "IIC3452",
                courseTitle = "Mobile App Dev",
                lecturerName = "Dr. Kasun Silva",
                dateIso = "2026-11-28",
                startTime = "12:00",
                endTime = "10:00"
            ).isValid
        )

        assertTrue(
            AuthValidator.validateReservationFields(
                venueCode = "LAB-A1",
                courseCode = "IIC3452",
                courseTitle = "Mobile App Dev",
                lecturerName = "Dr. Kasun Silva",
                dateIso = "2026-11-28",
                startTime = "10:00",
                endTime = "12:00"
            ).isValid
        )
    }

    @Test
    fun `password hasher produces deterministic sha256 match`() {
        val hash1 = PasswordHasher.sha256("pass123")
        val hash2 = PasswordHasher.sha256("pass123")
        assertEquals(64, hash1.length)
        assertEquals(hash1, hash2)
        assertTrue(PasswordHasher.matches("pass123", hash1))
        assertFalse(PasswordHasher.matches("wrongpass", hash1))
    }

    @Test
    fun `reservation model computes labels, ownership, and equipment list`() {
        val reservation = Reservation(
            id = 1L,
            venueCode = "LAB-A1",
            venueName = "Software Engineering Lab 01",
            venueType = VenueType.LAB,
            building = "Technology Block A",
            capacity = 45,
            equipment = "45 Workstations, 4K Projector, Gigabit LAN",
            courseCode = "IIC3452",
            courseTitle = "Mobile Application Development",
            lecturerName = "Dr. Kasun Silva",
            dateIso = "2026-11-28",
            startTime = "08:30",
            endTime = "10:30",
            bookedByUserId = "LEC1001",
            status = ReservationStatus.CONFIRMED,
            notes = "Bring USB cables"
        )

        assertEquals("08:30 – 10:30", reservation.timeSlotLabel)
        assertFalse(reservation.isAvailableSlot)
        assertTrue(reservation.isOwnedBy("lec1001"))
        assertEquals(listOf("45 Workstations", "4K Projector", "Gigabit LAN"), reservation.equipmentList())
        assertEquals(UserRole.LECTURER, UserRole.fromString("lecturer"))
    }
}
