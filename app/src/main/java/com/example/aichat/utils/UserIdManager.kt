package com.example.aichat.utils

import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manager untuk mengelola User ID unik per instalasi aplikasi
 * User ID digunakan untuk sesi chat di server AI
 */
@Singleton
class UserIdManager @Inject constructor(
    private val encryptionManager: EncryptionManager
) {

    /**
     * Ambil User ID yang sudah ada atau buat baru
     * User ID bersifat permanen per instalasi (disimpan terenkripsi)
     */
    fun getUserId(): String {
        val savedId = encryptionManager.getUserId()
        return if (savedId != null) {
            savedId
        } else {
            // Buat ID baru jika belum ada
            val newId = "android_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            encryptionManager.saveUserId(newId)
            newId
        }
    }

    /**
     * Reset User ID (buat ID baru)
     * Ini akan menghapus konteks AI di server
     */
    fun resetUserId(): String {
        val newId = "android_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        encryptionManager.saveUserId(newId)
        return newId
    }
}
