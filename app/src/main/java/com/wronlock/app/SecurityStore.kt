package com.wronlock.app

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object SecurityStore {
    private const val PREFS = "wron_secure_prefs"
    private const val ITERATIONS = 160_000
    private const val KEY_LENGTH = 256
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun setCredential(context: Context, value: String, mode: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derive(value, salt)
        prefs(context).edit()
            .putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("hash", Base64.encodeToString(hash, Base64.NO_WRAP))
            .putString("mode", mode).apply()
    }
    fun hasCredential(context: Context) = prefs(context).contains("hash")
    fun mode(context: Context) = prefs(context).getString("mode", "PIN") ?: "PIN"
    fun verify(context: Context, value: String): Boolean {
        val p = prefs(context)
        val salt = p.getString("salt", null) ?: return false
        val hash = p.getString("hash", null) ?: return false
        return MessageDigest.isEqual(
            Base64.decode(hash, Base64.NO_WRAP),
            derive(value, Base64.decode(salt, Base64.NO_WRAP))
        )
    }
    private fun derive(value: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(value.toCharArray(), salt, ITERATIONS, KEY_LENGTH)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }
    fun lockedPackages(context: Context): MutableSet<String> =
        prefs(context).getStringSet("locked_packages", emptySet())?.toMutableSet() ?: mutableSetOf()
    fun saveLockedPackages(context: Context, packages: Set<String>) {
        prefs(context).edit().putStringSet("locked_packages", packages.toSet()).apply()
    }
}
