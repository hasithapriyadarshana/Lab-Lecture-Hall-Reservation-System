package com.example.lablecturehallreservationsystem.validation

import java.security.MessageDigest

/**
 * Computes SHA-256 hex digests so credentials are never stored in plaintext in SQLite.
 */
object PasswordHasher {
    fun sha256(rawPassword: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(rawPassword.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun matches(rawPassword: String, expectedHash: String): Boolean =
        sha256(rawPassword).equals(expectedHash, ignoreCase = true)
}
