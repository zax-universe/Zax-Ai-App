package com.example.aichat.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manager untuk menyimpan dan mengambil data sensitif dengan enkripsi
 * Menggunakan EncryptedSharedPreferences dengan Android Keystore
 * API Key tersimpan terenkripsi dan hanya bisa dibaca oleh aplikasi ini
 */
@Singleton
class EncryptionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    companion object {
        // Nama file SharedPreferences yang terenkripsi
        private const val ENCRYPTED_PREFS_FILE = "aichat_secure_prefs"

        // Kunci-kunci untuk penyimpanan
        const val KEY_API_KEY = "api_key"
        const val KEY_USER_ID = "user_id"
        const val KEY_USER_NAME = "user_name"
        const val KEY_SYSTEM_PROMPT = "system_prompt"
        const val KEY_SELECTED_VOICE = "selected_voice"
        const val KEY_TTS_ENABLED = "tts_enabled"
        const val KEY_TTS_SPEED = "tts_speed"
        const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
        const val KEY_APP_LOCK_PIN = "app_lock_pin"
        const val KEY_INCOGNITO_MODE = "incognito_mode"
        const val KEY_AI_NAME = "ai_name"
        const val KEY_OWNER_NAME = "owner_name"

        // Nilai default
        const val DEFAULT_API_KEY = "Bell409"
        const val DEFAULT_VOICE = "dabi"
        const val DEFAULT_TTS_SPEED = 0.9f
        const val DEFAULT_AI_NAME = "Dabi"
        const val DEFAULT_OWNER_NAME = "yumi"
    }

    // Lazy initialization untuk EncryptedSharedPreferences
    private val encryptedPrefs: SharedPreferences by lazy {
        createEncryptedPrefs()
    }

    /**
     * Membuat instance EncryptedSharedPreferences
     * Menggunakan MasterKey yang disimpan di Android Keystore
     */
    private fun createEncryptedPrefs(): SharedPreferences {
        // Buat MasterKey menggunakan AES256_GCM
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        return EncryptedSharedPreferences.create(
            context,
            ENCRYPTED_PREFS_FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    // ============================================================
    // API KEY
    // ============================================================

    /** Simpan API Key (terenkripsi otomatis) */
    fun saveApiKey(apiKey: String) {
        encryptedPrefs.edit().putString(KEY_API_KEY, apiKey).apply()
    }

    /** Ambil API Key (terdekripsi otomatis) */
    fun getApiKey(): String {
        return encryptedPrefs.getString(KEY_API_KEY, DEFAULT_API_KEY) ?: DEFAULT_API_KEY
    }

    // ============================================================
    // USER SETTINGS
    // ============================================================

    fun saveUserId(userId: String) {
        encryptedPrefs.edit().putString(KEY_USER_ID, userId).apply()
    }

    fun getUserId(): String? {
        return encryptedPrefs.getString(KEY_USER_ID, null)
    }

    fun saveUserName(name: String) {
        encryptedPrefs.edit().putString(KEY_USER_NAME, name).apply()
    }

    fun getUserName(): String {
        return encryptedPrefs.getString(KEY_USER_NAME, "User") ?: "User"
    }

    // ============================================================
    // AI SETTINGS
    // ============================================================

    fun saveAiName(name: String) {
        encryptedPrefs.edit().putString(KEY_AI_NAME, name).apply()
    }

    fun getAiName(): String {
        return encryptedPrefs.getString(KEY_AI_NAME, DEFAULT_AI_NAME) ?: DEFAULT_AI_NAME
    }

    fun saveOwnerName(name: String) {
        encryptedPrefs.edit().putString(KEY_OWNER_NAME, name).apply()
    }

    fun getOwnerName(): String {
        return encryptedPrefs.getString(KEY_OWNER_NAME, DEFAULT_OWNER_NAME) ?: DEFAULT_OWNER_NAME
    }

    fun saveSystemPrompt(prompt: String) {
        encryptedPrefs.edit().putString(KEY_SYSTEM_PROMPT, prompt).apply()
    }

    fun getSystemPrompt(): String {
        return encryptedPrefs.getString(
            KEY_SYSTEM_PROMPT,
            com.example.aichat.data.api.ChatRequest.DEFAULT_SYSTEM_PROMPT
        ) ?: com.example.aichat.data.api.ChatRequest.DEFAULT_SYSTEM_PROMPT
    }

    // ============================================================
    // TTS SETTINGS
    // ============================================================

    fun saveTtsEnabled(enabled: Boolean) {
        encryptedPrefs.edit().putBoolean(KEY_TTS_ENABLED, enabled).apply()
    }

    fun isTtsEnabled(): Boolean {
        return encryptedPrefs.getBoolean(KEY_TTS_ENABLED, false)
    }

    fun saveSelectedVoice(voice: String) {
        encryptedPrefs.edit().putString(KEY_SELECTED_VOICE, voice).apply()
    }

    fun getSelectedVoice(): String {
        return encryptedPrefs.getString(KEY_SELECTED_VOICE, DEFAULT_VOICE) ?: DEFAULT_VOICE
    }

    fun saveTtsSpeed(speed: Float) {
        encryptedPrefs.edit().putFloat(KEY_TTS_SPEED, speed).apply()
    }

    fun getTtsSpeed(): Float {
        return encryptedPrefs.getFloat(KEY_TTS_SPEED, DEFAULT_TTS_SPEED)
    }

    // ============================================================
    // APP LOCK
    // ============================================================

    fun saveAppLockEnabled(enabled: Boolean) {
        encryptedPrefs.edit().putBoolean(KEY_APP_LOCK_ENABLED, enabled).apply()
    }

    fun isAppLockEnabled(): Boolean {
        return encryptedPrefs.getBoolean(KEY_APP_LOCK_ENABLED, false)
    }

    fun saveAppLockPin(pin: String) {
        // PIN juga disimpan terenkripsi
        encryptedPrefs.edit().putString(KEY_APP_LOCK_PIN, pin).apply()
    }

    fun getAppLockPin(): String? {
        return encryptedPrefs.getString(KEY_APP_LOCK_PIN, null)
    }

    fun verifyPin(inputPin: String): Boolean {
        val savedPin = getAppLockPin() ?: return false
        return inputPin == savedPin
    }

    // ============================================================
    // INCOGNITO MODE
    // ============================================================

    fun saveIncognitoMode(enabled: Boolean) {
        encryptedPrefs.edit().putBoolean(KEY_INCOGNITO_MODE, enabled).apply()
    }

    fun isIncognitoMode(): Boolean {
        return encryptedPrefs.getBoolean(KEY_INCOGNITO_MODE, false)
    }
}
