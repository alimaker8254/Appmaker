package com.wron.app

import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object SecurePin {
    fun createHash(pin: String, salt: ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }): Pair<String, String> {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 120_000, 256)
        val hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        return salt.toHex() to hash.toHex()
    }
    fun verify(pin: String, saltHex: String, hashHex: String): Boolean {
        return try {
            val salt = saltHex.hexToBytes()
            val expected = hashHex.hexToBytes()
            val spec = PBEKeySpec(pin.toCharArray(), salt, 120_000, 256)
            val actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            spec.clearPassword()
            actual.contentEquals(expected)
        } catch (_: Exception) { false }
    }
    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
    private fun String.hexToBytes() = chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
