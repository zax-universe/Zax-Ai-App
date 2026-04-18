package com.example.aichat.data.api

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

/**
 * Interface Retrofit untuk semua endpoint termai.cc
 * Semua endpoint memerlukan query parameter ?key={apiKey}
 */
interface ApiService {

    /**
     * Kirim pesan ke AI (Logic Bell)
     * POST /api/chat/logic-bell?key={apiKey}
     */
    @POST("api/chat/logic-bell")
    suspend fun sendMessage(
        @Query("key") apiKey: String,
        @Body request: ChatRequest
    ): Response<ChatResponse>

    /**
     * Reset sesi chat AI
     * GET /api/chat/logic-bell/reset?id={userId}&key={apiKey}
     */
    @GET("api/chat/logic-bell/reset")
    suspend fun resetSession(
        @Query("id") userId: String,
        @Query("key") apiKey: String
    ): Response<ResetResponse>

    /**
     * Text-to-Speech menggunakan ElevenLabs
     * GET /api/text2speech/elevenlabs?text={text}&voice={voice}&pitch=0&speed=0.9&key={apiKey}
     * Response: Binary audio (MP3)
     */
    @GET("api/text2speech/elevenlabs")
    @Streaming
    suspend fun textToSpeech(
        @Query("text") text: String,
        @Query("voice") voice: String,
        @Query("pitch") pitch: Int = 0,
        @Query("speed") speed: Double = 0.9,
        @Query("key") apiKey: String
    ): Response<ResponseBody>

    /**
     * Cek status dan informasi API Key
     * GET /api/tools/key-checker?key={apiKey}
     */
    @GET("api/tools/key-checker")
    suspend fun checkApiKey(
        @Query("key") apiKey: String
    ): Response<KeyCheckerResponse>
}
