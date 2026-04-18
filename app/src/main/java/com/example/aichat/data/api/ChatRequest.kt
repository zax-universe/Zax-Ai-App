package com.example.aichat.data.api

import com.google.gson.annotations.SerializedName

// ============================================================
// REQUEST MODELS
// ============================================================

/**
 * Model request untuk endpoint chat Logic Bell
 * Dikirim sebagai body JSON ke /api/chat/logic-bell
 */
data class ChatRequest(
    @SerializedName("text") val text: String,
    @SerializedName("id") val id: String,
    @SerializedName("fullainame") val fullAiName: String = "Dabi",
    @SerializedName("nickainame") val nickAiName: String = "Dabi",
    @SerializedName("senderName") val senderName: String = "User",
    @SerializedName("ownerName") val ownerName: String = "yumi",
    @SerializedName("date") val date: String,
    @SerializedName("role") val role: String = "pengguna",
    @SerializedName("msgtype") val msgType: String = "text",
    @SerializedName("custom_profile") val customProfile: String = DEFAULT_SYSTEM_PROMPT,
    @SerializedName("commands") val commands: List<CommandItem> = defaultCommands()
) {
    companion object {
        // System prompt default untuk Dabi
        const val DEFAULT_SYSTEM_PROMPT = """Kamu bernama Dabi, kamu adalah gadis berusia 19 tahun yang cerdas, 
ramah, dan suka membantu. Kamu berbicara dalam Bahasa Indonesia dengan santai namun tetap sopan. 
Kamu ahli dalam teknologi, pemrograman, dan berbagai topik ilmu pengetahuan. 
Ketika menjawab pertanyaan tentang kode, selalu gunakan syntax highlighting yang tepat. 
Kamu adalah asisten AI yang dibuat untuk membantu pengguna dengan berbagai kebutuhan mereka."""

        // Daftar command default
        fun defaultCommands() = listOf(
            CommandItem(
                description = "Jika pesan meminta respons suara atau audio",
                output = CommandOutput(cmd = listOf("voice"), msg = "")
            ),
            CommandItem(
                description = "Jika pesan adalah permintaan menu atau daftar fitur",
                output = CommandOutput(cmd = listOf("menu"))
            ),
            CommandItem(
                description = "Jika pesan berisi kode program atau permintaan kode",
                output = CommandOutput(cmd = listOf("code"), msg = "")
            )
        )
    }
}

/**
 * Model untuk setiap item command yang dikirim ke API
 */
data class CommandItem(
    @SerializedName("description") val description: String,
    @SerializedName("output") val output: CommandOutput
)

/**
 * Model output dari command
 */
data class CommandOutput(
    @SerializedName("cmd") val cmd: List<String>,
    @SerializedName("msg") val msg: String? = null
)

// ============================================================
// RESPONSE MODELS
// ============================================================

/**
 * Response utama dari endpoint chat
 */
data class ChatResponse(
    @SerializedName("status") val status: Boolean,
    @SerializedName("data") val data: ChatResponseData?,
    @SerializedName("message") val message: String? = null
)

/**
 * Data di dalam response chat
 * cmd menentukan aksi yang harus dilakukan aplikasi
 */
data class ChatResponseData(
    @SerializedName("cmd") val cmd: String?,   // "voice" | "menu" | "code" | "stiker" | null
    @SerializedName("msg") val msg: String?     // Teks respons dari AI
)

/**
 * Response dari endpoint reset sesi
 */
data class ResetResponse(
    @SerializedName("m") val message: String?,
    @SerializedName("status") val status: Boolean? = true
)

/**
 * Response dari endpoint cek API Key
 */
data class KeyCheckerResponse(
    @SerializedName("status") val status: Boolean,
    @SerializedName("data") val data: KeyData?
)

/**
 * Data informasi API Key
 */
data class KeyData(
    @SerializedName("plan") val plan: String?,       // "free" | "premium"
    @SerializedName("limit") val limit: Int?,         // Total limit
    @SerializedName("usage") val usage: Int?,         // Sudah dipakai
    @SerializedName("remaining") val remaining: Int?, // Sisa
    @SerializedName("expired") val expired: String?   // Tanggal expired
)

// ============================================================
// KONSTANTA
// ============================================================

/**
 * Konstanta untuk nilai cmd dari API
 */
object ApiCommand {
    const val VOICE = "voice"
    const val MENU = "menu"
    const val CODE = "code"
    const val STIKER = "stiker"
    const val IMAGE_TO_IMAGE = "i2i"
    const val PLAY = "play"
}

/**
 * Daftar suara yang tersedia untuk TTS ElevenLabs
 */
object TtsVoice {
    const val DABI = "dabi"
    const val PRABOWO = "prabowo"
    const val BELLA = "bella"
    const val MEGAWATI = "megawati"
    const val ANYA = "anya"
    const val JOKOWI = "jokowi"
    const val THOMAS_SHELBY = "thomas_shelby"
    const val MICHI_JKT48 = "michi_jkt48"
    const val NOKOTAN = "nokotan"
    const val ADAM = "adam"
    const val KEQING = "keqing"
    const val RAIDEN = "raiden"
    const val YANAMI_ANNA = "yanami_anna"
    const val MAS_KHAN_ID = "MasKhanID"
    const val MYKA = "Myka"
    const val CELZO_ID = "CelzoID"
    const val BOBOIBOY = "boboiboy"
    const val ECHILLING = "echilling"
    const val YANZGPT = "yanzgpt"

    // Semua suara untuk ditampilkan di Settings
    val allVoices = listOf(
        DABI, PRABOWO, BELLA, MEGAWATI, ANYA, JOKOWI,
        THOMAS_SHELBY, MICHI_JKT48, NOKOTAN, ADAM, KEQING,
        RAIDEN, YANAMI_ANNA, MAS_KHAN_ID, MYKA, CELZO_ID,
        BOBOIBOY, ECHILLING, YANZGPT
    )
}
