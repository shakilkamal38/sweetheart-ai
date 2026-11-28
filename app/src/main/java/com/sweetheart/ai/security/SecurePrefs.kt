package com.sweetheart.ai.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Stores the Gemini API key and user settings encrypted on the device
 * (AES256 via Android Keystore). Nothing is hardcoded in the source.
 */
class SecurePrefs(context: Context) {

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "sweetheart_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    var apiKey: String
        get() = prefs.getString(KEY_API, "") ?: ""
        set(value) { prefs.edit().putString(KEY_API, value.trim()).apply() }

    var model: String
        get() = prefs.getString(KEY_MODEL, DEFAULT_MODEL)?.ifBlank { DEFAULT_MODEL } ?: DEFAULT_MODEL
        set(value) { prefs.edit().putString(KEY_MODEL, value.trim()).apply() }

    var temperature: Float
        get() = prefs.getFloat(KEY_TEMP, 0.9f)
        set(value) { prefs.edit().putFloat(KEY_TEMP, value).apply() }

    /** "girlfriend" or "assistant" */
    var mode: String
        get() = prefs.getString(KEY_MODE, "girlfriend") ?: "girlfriend"
        set(value) { prefs.edit().putString(KEY_MODE, value).apply() }

    var userName: String
        get() = prefs.getString(KEY_NAME, "") ?: ""
        set(value) { prefs.edit().putString(KEY_NAME, value.trim()).apply() }

    companion object {
        const val DEFAULT_MODEL = "gemini-2.0-flash"
        private const val KEY_API = "gemini_api_key"
        private const val KEY_MODEL = "gemini_model"
        private const val KEY_TEMP = "temperature"
        private const val KEY_MODE = "mode"
        private const val KEY_NAME = "user_name"
    }
}
