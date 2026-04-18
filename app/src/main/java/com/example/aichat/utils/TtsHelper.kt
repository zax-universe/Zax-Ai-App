package com.example.aichat.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.example.aichat.data.api.TtsVoice
import com.example.aichat.data.repository.ApiResult
import com.example.aichat.data.repository.ChatRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Helper untuk Text-to-Speech menggunakan API ElevenLabs via termai.cc
 * Mengunduh audio MP3 dan memutarnya menggunakan MediaPlayer
 */
@Singleton
class TtsHelper @Inject constructor(
    @ApplicationContext private val context: Context,
    private val chatRepository: ChatRepository,
    private val encryptionManager: EncryptionManager
) {

    companion object {
        private const val TAG = "TtsHelper"
        private const val CACHE_DIR = "tts_cache"
    }

    private var mediaPlayer: MediaPlayer? = null
    private var isPlaying = false

    /**
     * Callback untuk status TTS
     */
    interface TtsCallback {
        fun onStart()
        fun onComplete()
        fun onError(message: String)
    }

    /**
     * Putar teks sebagai suara
     * @param text Teks yang akan diucapkan
     * @param callback Callback untuk status pemutaran
     */
    fun speak(text: String, callback: TtsCallback? = null) {
        if (!encryptionManager.isTtsEnabled()) return

        val voice = encryptionManager.getSelectedVoice()

        CoroutineScope(Dispatchers.IO).launch {
            withContext(Dispatchers.Main) {
                callback?.onStart()
            }

            // Cek cache terlebih dahulu
            val cacheFile = getCacheFile(text, voice)

            if (cacheFile.exists()) {
                // Gunakan cache jika ada
                Log.d(TAG, "Menggunakan cache audio untuk TTS")
                withContext(Dispatchers.Main) {
                    playAudioFile(cacheFile, callback)
                }
                return@launch
            }

            // Unduh audio dari API
            when (val result = chatRepository.textToSpeech(text, voice)) {
                is ApiResult.Success -> {
                    try {
                        // Simpan ke file cache
                        val bytes = result.data.bytes()
                        cacheFile.parentFile?.mkdirs()
                        FileOutputStream(cacheFile).use { it.write(bytes) }

                        withContext(Dispatchers.Main) {
                            playAudioFile(cacheFile, callback)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error menyimpan audio ke cache", e)
                        withContext(Dispatchers.Main) {
                            callback?.onError("Gagal memproses audio")
                        }
                    }
                }
                is ApiResult.Error -> {
                    Log.e(TAG, "Error TTS API: ${result.message}")
                    withContext(Dispatchers.Main) {
                        callback?.onError(result.message)
                    }
                }
                else -> {}
            }
        }
    }

    /**
     * Putar file audio MP3
     */
    private fun playAudioFile(file: File, callback: TtsCallback?) {
        stopSpeaking()

        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )

            setDataSource(file.absolutePath)
            prepareAsync()

            setOnPreparedListener {
                isPlaying = true
                start()
                callback?.onStart()
            }

            setOnCompletionListener {
                isPlaying = false
                callback?.onComplete()
                release()
                mediaPlayer = null
            }

            setOnErrorListener { _, what, extra ->
                Log.e(TAG, "MediaPlayer error: what=$what, extra=$extra")
                isPlaying = false
                callback?.onError("Error saat memutar audio")
                true
            }
        }
    }

    /**
     * Hentikan pemutaran suara
     */
    fun stopSpeaking() {
        mediaPlayer?.apply {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null
        isPlaying = false
    }

    /**
     * Cek apakah sedang berbicara
     */
    fun isSpeaking(): Boolean = isPlaying

    /**
     * Buat nama file cache dari teks dan suara
     */
    private fun getCacheFile(text: String, voice: String): File {
        val hash = (text + voice).hashCode().toString()
        val cacheDir = File(context.cacheDir, CACHE_DIR)
        return File(cacheDir, "tts_${hash}.mp3")
    }

    /**
     * Bersihkan semua cache TTS
     */
    fun clearCache() {
        val cacheDir = File(context.cacheDir, CACHE_DIR)
        cacheDir.deleteRecursively()
    }
}
