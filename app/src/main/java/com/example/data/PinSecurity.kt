package com.example.data

import java.security.MessageDigest
import java.security.SecureRandom

object PinSecurity {
    private val random = SecureRandom()

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(candidate: String, salt: String, expectedHash: String): Boolean {
        if (candidate.length != 4 || expectedHash.isBlank()) return false
        val actual = hashPin(candidate, salt)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun isValidPinFormat(pin: String): Boolean =
        pin.length == 4 && pin.all { it.isDigit() }
}
