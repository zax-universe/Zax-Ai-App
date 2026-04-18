package com.example.aichat.utils

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import java.util.Locale

/**
 * Helper untuk Speech-to-Text menggunakan Android SpeechRecognizer bawaan
 * Mengubah suara user menjadi teks untuk dikirim ke AI
 */
class SpeechHelper(private val context: Context) {

    companion object {
        private const val TAG = "SpeechHelper"
    }

    private var speechRecognizer: SpeechRecognizer? = null

    /**
     * Interface callback untuk hasil pengenalan suara
     */
    interface SpeechCallback {
        fun onReadyForSpeech()        // Siap mendengarkan
        fun onBeginningOfSpeech()     // User mulai bicara
        fun onResult(text: String)    // Hasil teks dari suara
        fun onError(errorCode: Int)   // Terjadi error
        fun onEndOfSpeech()           // User selesai bicara
    }

    private var callback: SpeechCallback? = null

    /**
     * Cek apakah device mendukung speech recognition
     */
    fun isAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context)
    }

    /**
     * Mulai mendengarkan suara user
     * @param callback Callback untuk hasil pengenalan
     */
    fun startListening(callback: SpeechCallback) {
        this.callback = callback

        // Hentikan jika sedang aktif
        stopListening()

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizer?.setRecognitionListener(createListener())

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "id-ID") // Bahasa Indonesia
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)        // Hasil parsial
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1000L)
        }

        speechRecognizer?.startListening(intent)
        Log.d(TAG, "Mulai mendengarkan suara...")
    }

    /**
     * Hentikan pendengar suara
     */
    fun stopListening() {
        speechRecognizer?.apply {
            stopListening()
            cancel()
            destroy()
        }
        speechRecognizer = null
    }

    /**
     * Buat RecognitionListener
     */
    private fun createListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            Log.d(TAG, "Siap mendengarkan")
            callback?.onReadyForSpeech()
        }

        override fun onBeginningOfSpeech() {
            Log.d(TAG, "User mulai bicara")
            callback?.onBeginningOfSpeech()
        }

        override fun onRmsChanged(rmsdB: Float) {
            // Level volume input suara (bisa digunakan untuk animasi)
        }

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            Log.d(TAG, "User selesai bicara")
            callback?.onEndOfSpeech()
        }

        override fun onError(error: Int) {
            val errorMsg = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Error audio"
                SpeechRecognizer.ERROR_CLIENT -> "Error client"
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Tidak ada izin mikrofon"
                SpeechRecognizer.ERROR_NETWORK -> "Error jaringan"
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Timeout jaringan"
                SpeechRecognizer.ERROR_NO_MATCH -> "Tidak ada yang cocok"
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Pengenal sibuk"
                SpeechRecognizer.ERROR_SERVER -> "Error server"
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Timeout suara"
                else -> "Error tidak diketahui: $error"
            }
            Log.e(TAG, "Error pengenalan suara: $errorMsg")
            callback?.onError(error)
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull() ?: ""
            Log.d(TAG, "Hasil pengenalan: $text")
            if (text.isNotEmpty()) {
                callback?.onResult(text)
            } else {
                callback?.onError(SpeechRecognizer.ERROR_NO_MATCH)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            // Hasil parsial (bisa digunakan untuk preview teks)
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    /**
     * Bersihkan resource
     */
    fun destroy() {
        stopListening()
        callback = null
    }
}
