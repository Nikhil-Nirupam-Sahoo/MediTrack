package com.meditrack.app.util

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordUtils {
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH = 256

    data class Hashed(val hash: String, val salt: String)

    fun hash(password: String, existingSalt: String? = null): Hashed {
        val random = SecureRandom()
        val saltBytes = if (existingSalt != null) {
            Base64.decode(existingSalt, Base64.NO_WRAP)
        } else {
            ByteArray(16).also { random.nextBytes(it) }
        }
        val spec = PBEKeySpec(password.toCharArray(), saltBytes, ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hashBytes = factory.generateSecret(spec).encoded
        return Hashed(
            hash = Base64.encodeToString(hashBytes, Base64.NO_WRAP),
            salt = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        )
    }

    fun verify(password: String, storedHash: String, salt: String): Boolean {
        return runCatching {
            val candidate = hash(password, salt).hash
            MessageDigest.isEqual(
                Base64.decode(candidate, Base64.NO_WRAP),
                Base64.decode(storedHash, Base64.NO_WRAP)
            )
        }.getOrDefault(false)
    }
}
