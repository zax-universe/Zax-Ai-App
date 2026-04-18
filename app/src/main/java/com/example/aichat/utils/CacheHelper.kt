package com.example.aichat.utils

import com.example.aichat.data.local.ChatMessageEntity
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Helper untuk Incognito Mode
 * Saat incognito aktif, pesan tidak disimpan ke database
 */
@Singleton
class IncognitoModeHelper @Inject constructor(
    private val encryptionManager: EncryptionManager
) {
    // Buffer sementara untuk pesan incognito (hilang saat activity destroy)
    private val tempMessages = mutableListOf<ChatMessageEntity>()

    fun isIncognito(): Boolean = encryptionManager.isIncognitoMode()

    fun addTempMessage(message: ChatMessageEntity) {
        tempMessages.add(message)
    }

    fun getTempMessages(): List<ChatMessageEntity> = tempMessages.toList()

    fun clearTempMessages() {
        tempMessages.clear()
    }
}

/**
 * Helper untuk response cache
 * Menyimpan respons AI agar tidak perlu memanggil API lagi untuk pertanyaan yang sama
 */
@Singleton
class ResponseCacheHelper @Inject constructor() {

    // Cache sederhana di memori: Map<hash_pertanyaan, jawaban>
    private val cache = LinkedHashMap<Int, String>(50, 0.75f, true)
    private val maxCacheSize = 50

    /**
     * Simpan respons ke cache
     */
    fun put(question: String, response: String) {
        val key = question.trim().lowercase().hashCode()
        if (cache.size >= maxCacheSize) {
            // Hapus entri paling lama jika cache penuh
            cache.entries.firstOrNull()?.let { cache.remove(it.key) }
        }
        cache[key] = response
    }

    /**
     * Ambil respons dari cache jika ada
     * @return Respons dari cache, atau null jika tidak ada
     */
    fun get(question: String): String? {
        val key = question.trim().lowercase().hashCode()
        return cache[key]
    }

    /**
     * Cek apakah pertanyaan ada di cache
     */
    fun has(question: String): Boolean {
        val key = question.trim().lowercase().hashCode()
        return cache.containsKey(key)
    }

    /**
     * Bersihkan semua cache
     */
    fun clear() {
        cache.clear()
    }

    /**
     * Jumlah item di cache
     */
    fun size(): Int = cache.size
}
