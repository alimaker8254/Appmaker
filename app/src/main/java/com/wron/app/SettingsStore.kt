package com.wron.app

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.wronStore by preferencesDataStore(name = "wron_settings")

data class WronSettings(
    val pinSalt: String = "",
    val pinHash: String = "",
    val volume: Float = 0.65f,
    val musicUri: String = "",
    val background: Long = 0xFFFFF8E9,
    val card: Long = 0xFFFFFDF7,
    val gold: Long = 0xFFC49A45,
    val customColors: Map<String, Long> = emptyMap()
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val pinSalt = stringPreferencesKey("pin_salt")
        val pinHash = stringPreferencesKey("pin_hash")
        val volume = floatPreferencesKey("volume")
        val musicUri = stringPreferencesKey("music_uri")
        val background = longPreferencesKey("background")
        val card = longPreferencesKey("card")
        val gold = longPreferencesKey("gold")
        val customColors = stringPreferencesKey("custom_colors")
    }

    val settings = context.wronStore.data.map { p ->
        WronSettings(
            pinSalt = p[Keys.pinSalt] ?: "",
            pinHash = p[Keys.pinHash] ?: "",
            volume = p[Keys.volume] ?: 0.65f,
            musicUri = p[Keys.musicUri] ?: "",
            background = p[Keys.background] ?: 0xFFFFF8E9,
            card = p[Keys.card] ?: 0xFFFFFDF7,
            gold = p[Keys.gold] ?: 0xFFC49A45,
            customColors = try {
                val json = JSONObject(p[Keys.customColors] ?: "{}")
                buildMap { json.keys().forEach { key -> put(key, json.getLong(key)) } }
            } catch (_: Exception) {
                emptyMap()
            }
        )
    }

    suspend fun savePin(pin: String) {
        val (salt, hash) = SecurePin.createHash(pin)
        context.wronStore.edit { it[Keys.pinSalt] = salt; it[Keys.pinHash] = hash }
    }

    suspend fun saveVolume(value: Float) {
        context.wronStore.edit { it[Keys.volume] = value.coerceIn(0f, 1f) }
    }

    suspend fun saveMusic(uri: String) {
        context.wronStore.edit { it[Keys.musicUri] = uri }
    }

    suspend fun saveColors(background: Long, card: Long, gold: Long) {
        context.wronStore.edit {
            it[Keys.background] = background
            it[Keys.card] = card
            it[Keys.gold] = gold
        }
    }

    suspend fun saveAllColors(
        background: Long,
        card: Long,
        gold: Long,
        colors: Map<String, Long>
    ) {
        val json = JSONObject()
        colors.forEach { (key, value) -> json.put(key, value) }
        context.wronStore.edit { prefs ->
            prefs[Keys.background] = background
            prefs[Keys.card] = card
            prefs[Keys.gold] = gold
            prefs[Keys.customColors] = json.toString()
        }
    }

    suspend fun saveCustomColors(colors: Map<String, Long>) {
        val json = JSONObject()
        colors.forEach { (key, value) -> json.put(key, value) }
        context.wronStore.edit { it[Keys.customColors] = json.toString() }
    }
}
