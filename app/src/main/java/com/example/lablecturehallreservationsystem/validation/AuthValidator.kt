package com.example.lablecturehallreservationsystem.validation

/**
 * Outcome of validating a single form field or form payload.
 */
data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
) {
    companion object {
        fun ok(): ValidationResult = ValidationResult(isValid = true)
        fun error(message: String): ValidationResult = ValidationResult(isValid = false, errorMessage = message)
    }
}

/**
 * Pure Kotlin validation rules for authentication and reservation inputs.
 * Kept framework-independent so every rule can be verified with local JUnit tests.
 */
object AuthValidator {

    private val USER_ID_REGEX = Regex("^[A-Za-z0-9._-]{4,20}$")
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val DATE_ISO_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val TIME_24H_REGEX = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

    fun validateUserId(rawUserId: String): ValidationResult {
        val userId = rawUserId.trim()
        return when {
            userId.isEmpty() -> ValidationResult.error("User ID is required.")
            userId.length < 4 -> ValidationResult.error("User ID must be at least 4 characters.")
            userId.contains(" ") -> ValidationResult.error("User ID cannot contain spaces.")
            !USER_ID_REGEX.matches(userId) ->
                ValidationResult.error("Use 4–20 letters, numbers, '.', '-', or '_'.")
            else -> ValidationResult.ok()
        }
    }

    fun validatePassword(rawPassword: String): ValidationResult {
        return when {
            rawPassword.isBlank() -> ValidationResult.error("Password is required.")
            rawPassword.length < 6 -> ValidationResult.error("Password must be at least 6 characters.")
            else -> ValidationResult.ok()
        }
    }

    fun validateFullName(rawName: String): ValidationResult {
        val name = rawName.trim()
        return when {
            name.isEmpty() -> ValidationResult.error("Full name is required.")
            name.length < 2 -> ValidationResult.error("Enter a valid full name.")
            else -> ValidationResult.ok()
        }
    }

    fun validateEmail(rawEmail: String): ValidationResult {
        val email = rawEmail.trim()
        return when {
            email.isEmpty() -> ValidationResult.error("University email is required.")
            !EMAIL_REGEX.matches(email) -> ValidationResult.error("Enter a valid email address.")
            else -> ValidationResult.ok()
        }
    }

    fun validateDepartment(rawDepartment: String): ValidationResult {
        val department = rawDepartment.trim()
        return when {
            department.isEmpty() -> ValidationResult.error("Department is required.")
            department.length < 2 -> ValidationResult.error("Enter a valid department.")
            else -> ValidationResult.ok()
        }
    }

    fun validatePasswordConfirmation(password: String, confirmPassword: String): ValidationResult {
        return when {
            confirmPassword.isBlank() -> ValidationResult.error("Please confirm your password.")
            password != confirmPassword -> ValidationResult.error("Passwords do not match.")
            else -> ValidationResult.ok()
        }
    }

    fun validateReservationFields(
        venueCode: String,
        courseCode: String,
        courseTitle: String,
        lecturerName: String,
        dateIso: String,
        startTime: String,
        endTime: String
    ): ValidationResult {
        if (venueCode.isBlank()) return ValidationResult.error("Please select a lab or lecture hall.")
        if (courseCode.trim().length < 3) return ValidationResult.error("Enter a valid course code (e.g., IIC3452).")
        if (courseTitle.trim().length < 3) return ValidationResult.error("Course title is required.")
        if (lecturerName.trim().length < 2) return ValidationResult.error("Lecturer or organizer name is required.")
        if (!DATE_ISO_REGEX.matches(dateIso.trim())) return ValidationResult.error("Select a valid date (YYYY-MM-DD).")
        if (!TIME_24H_REGEX.matches(startTime.trim())) return ValidationResult.error("Select a valid start time.")
        if (!TIME_24H_REGEX.matches(endTime.trim())) return ValidationResult.error("Select a valid end time.")
        if (endTime.trim() <= startTime.trim()) {
            return ValidationResult.error("End time must be after start time.")
        }
        return ValidationResult.ok()
    }
}
