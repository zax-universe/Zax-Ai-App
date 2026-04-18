package com.example.aichat.data.repository

import android.util.Log
import com.example.aichat.data.api.*
import com.example.aichat.data.local.*
import com.example.aichat.utils.EncryptionManager
import kotlinx.coroutines.flow.Flow
import okhttp3.ResponseBody
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Result wrapper untuk menangani success/error dari API
 */
sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val code: Int? = null) : ApiResult<Nothing>()
    object Loading : ApiResult<Nothing>()
}

/**
 * Repository utama untuk semua operasi chat
 * Menghubungkan UI dengan API dan Database
 */
@Singleton
class ChatRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionDao: ChatSessionDao,
    private val messageDao: ChatMessageDao,
    private val folderDao: ChatFolderDao,
    private val encryptionManager: EncryptionManager
) {

    companion object {
        private const val TAG = "ChatRepository"
        private val dateFormat = SimpleDateFormat("HH:mm:ss dd-MM-yyyy", Locale.getDefault())
    }

    // ============================================================
    // API CALLS
    // ============================================================

    /**
     * Kirim pesan ke AI dan dapatkan respons
     * @param userMessage Pesan dari user
     * @param sessionId ID sesi chat aktif
     */
    suspend fun sendMessage(userMessage: String, sessionId: String): ApiResult<ChatResponse> {
        return try {
            val apiKey = encryptionManager.getApiKey()
            val userId = encryptionManager.getUserId() ?: sessionId
            val userName = encryptionManager.getUserName()
            val aiName = encryptionManager.getAiName()
            val ownerName = encryptionManager.getOwnerName()
            val systemPrompt = encryptionManager.getSystemPrompt()

            // Format tanggal sesuai yang dibutuhkan API
            val currentDate = dateFormat.format(Date())

            val request = ChatRequest(
                text = userMessage,
                id = userId,
                fullAiName = aiName,
                nickAiName = aiName,
                senderName = userName,
                ownerName = ownerName,
                date = currentDate,
                customProfile = systemPrompt
            )

            Log.d(TAG, "Mengirim pesan ke API: ${request.text.take(50)}...")

            val response = apiService.sendMessage(apiKey, request)

            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.status) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error(body?.message ?: "Respons tidak valid dari server")
                }
            } else {
                handleApiError(response.code(), response.message())
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error saat mengirim pesan", e)
            ApiResult.Error(getNetworkErrorMessage(e))
        }
    }

    /**
     * Reset sesi chat di server AI
     * Setelah reset, AI tidak akan ingat percakapan sebelumnya
     */
    suspend fun resetSession(sessionId: String): ApiResult<ResetResponse> {
        return try {
            val apiKey = encryptionManager.getApiKey()
            val userId = encryptionManager.getUserId() ?: sessionId

            val response = apiService.resetSession(userId, apiKey)

            if (response.isSuccessful) {
                ApiResult.Success(response.body() ?: ResetResponse("Sesi berhasil direset"))
            } else {
                handleApiError(response.code(), response.message())
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error saat reset sesi", e)
            ApiResult.Error(getNetworkErrorMessage(e))
        }
    }

    /**
     * Minta server mengubah teks menjadi suara (TTS)
     * @param text Teks yang akan diucapkan
     * @param voice Nama suara yang dipilih
     */
    suspend fun textToSpeech(text: String, voice: String): ApiResult<ResponseBody> {
        return try {
            val apiKey = encryptionManager.getApiKey()
            val speed = encryptionManager.getTtsSpeed().toDouble()

            val response = apiService.textToSpeech(
                text = text,
                voice = voice,
                speed = speed,
                apiKey = apiKey
            )

            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error("Data audio kosong")
                }
            } else {
                handleApiError(response.code(), response.message())
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error saat TTS", e)
            ApiResult.Error(getNetworkErrorMessage(e))
        }
    }

    /**
     * Cek status API Key
     */
    suspend fun checkApiKey(apiKey: String): ApiResult<KeyCheckerResponse> {
        return try {
            val response = apiService.checkApiKey(apiKey)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error("Respons tidak valid")
                }
            } else {
                if (response.code() == 401) {
                    ApiResult.Error("API Key tidak valid", 401)
                } else {
                    handleApiError(response.code(), response.message())
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error saat cek API Key", e)
            ApiResult.Error(getNetworkErrorMessage(e))
        }
    }

    // ============================================================
    // DATABASE OPERATIONS - SESSIONS
    // ============================================================

    fun getAllActiveSessions(): Flow<List<ChatSessionEntity>> =
        sessionDao.getAllActiveSessions()

    fun getArchivedSessions(): Flow<List<ChatSessionEntity>> =
        sessionDao.getArchivedSessions()

    fun getSessionsByFolder(folder: String): Flow<List<ChatSessionEntity>> =
        sessionDao.getSessionsByFolder(folder)

    fun searchSessions(query: String): Flow<List<ChatSessionEntity>> =
        sessionDao.searchSessions(query)

    suspend fun createNewSession(): String {
        val sessionId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val session = ChatSessionEntity(
            sessionId = sessionId,
            title = "Chat Baru",
            createdAt = now,
            updatedAt = now
        )
        sessionDao.insertSession(session)
        return sessionId
    }

    suspend fun updateSessionTitle(sessionId: String, firstMessage: String) {
        // Ambil 30 karakter pertama pesan sebagai judul
        val title = firstMessage.take(30).trim()
        sessionDao.updateSessionTitle(sessionId, title, System.currentTimeMillis())
    }

    suspend fun togglePinSession(sessionId: String, isPinned: Boolean) {
        sessionDao.updatePinStatus(sessionId, isPinned)
    }

    suspend fun toggleArchiveSession(sessionId: String, isArchived: Boolean) {
        sessionDao.updateArchiveStatus(sessionId, isArchived)
    }

    suspend fun deleteSession(sessionId: String) {
        sessionDao.deleteSession(sessionId)
    }

    suspend fun deleteAllSessions() {
        sessionDao.deleteAllSessions()
    }

    // ============================================================
    // DATABASE OPERATIONS - MESSAGES
    // ============================================================

    fun getMessagesBySession(sessionId: String): Flow<List<ChatMessageEntity>> =
        messageDao.getMessagesBySession(sessionId)

    fun searchMessages(query: String): Flow<List<ChatMessageEntity>> =
        messageDao.searchMessages(query)

    /**
     * Simpan pesan ke database
     */
    suspend fun saveMessage(
        sessionId: String,
        role: String,
        content: String,
        cmd: String? = null,
        tokenUsed: Int = 0
    ): Long {
        val message = ChatMessageEntity(
            sessionId = sessionId,
            role = role,
            content = content,
            timestamp = System.currentTimeMillis(),
            cmd = cmd,
            tokenUsed = tokenUsed
        )
        return messageDao.insertMessage(message)
    }

    suspend fun deleteMessage(messageId: Long) {
        messageDao.deleteMessage(messageId)
    }

    suspend fun deleteAllMessagesInSession(sessionId: String) {
        messageDao.deleteMessagesBySession(sessionId)
    }

    // ============================================================
    // FOLDER OPERATIONS
    // ============================================================

    fun getAllFolders(): Flow<List<ChatFolderEntity>> = folderDao.getAllFolders()

    suspend fun createFolder(name: String, color: String = "#4A90D9") {
        folderDao.insertFolder(ChatFolderEntity(name, System.currentTimeMillis(), color))
    }

    suspend fun deleteFolder(name: String) {
        folderDao.deleteFolder(name)
    }

    // ============================================================
    // HELPER METHODS
    // ============================================================

    /**
     * Menangani error HTTP dari API
     */
    private fun <T> handleApiError(code: Int, message: String?): ApiResult<T> {
        return when (code) {
            401 -> ApiResult.Error("API Key tidak valid atau sudah kadaluarsa", 401)
            429 -> ApiResult.Error("Kuota API habis! Silakan upgrade plan.", 429)
            500 -> ApiResult.Error("Server bermasalah, coba lagi nanti", 500)
            503 -> ApiResult.Error("Server sedang tidak tersedia", 503)
            else -> ApiResult.Error("Error ${code}: ${message ?: "Tidak diketahui"}", code)
        }
    }

    /**
     * Mengubah exception menjadi pesan yang mudah dipahami
     */
    private fun getNetworkErrorMessage(e: Exception): String {
        return when {
            e.message?.contains("timeout", ignoreCase = true) == true ->
                "Koneksi timeout. Periksa internet kamu."
            e.message?.contains("Unable to resolve host", ignoreCase = true) == true ->
                "Tidak ada koneksi internet."
            e.message?.contains("Connection refused", ignoreCase = true) == true ->
                "Server tidak dapat dihubungi."
            else -> "Terjadi kesalahan: ${e.message ?: "Tidak diketahui"}"
        }
    }
}

    // Method tambahan untuk export
    suspend fun getSessionById(sessionId: String): ChatSessionEntity? {
        return sessionDao.getSessionById(sessionId)
    }
