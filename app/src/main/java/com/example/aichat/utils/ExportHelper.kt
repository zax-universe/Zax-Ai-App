package com.example.aichat.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.aichat.data.local.ChatMessageEntity
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*

/**
 * Helper untuk mengekspor percakapan chat ke berbagai format:
 * - Markdown (.md)
 * - JSON (.json)
 * - Teks biasa (.txt)
 */
object ExportHelper {

    private val dateFormat = SimpleDateFormat("dd-MM-yyyy_HH-mm", Locale.getDefault())
    private val displayDateFormat = SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id"))

    /**
     * Ekspor chat ke format Markdown
     */
    fun exportToMarkdown(
        context: Context,
        messages: List<ChatMessageEntity>,
        sessionTitle: String
    ): Uri? {
        return try {
            val fileName = "chat_${dateFormat.format(Date())}.md"
            val file = File(context.cacheDir, fileName)

            FileWriter(file).use { writer ->
                writer.write("# $sessionTitle\n\n")
                writer.write("*Diekspor pada: ${displayDateFormat.format(Date())}*\n\n---\n\n")

                messages.forEach { msg ->
                    val role = if (msg.role == "user") "**Kamu**" else "**Dabi**"
                    val time = displayDateFormat.format(Date(msg.timestamp))
                    writer.write("$role _(${time})_\n\n")
                    writer.write("${msg.content}\n\n---\n\n")
                }
            }

            getUriForFile(context, file)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Ekspor chat ke format JSON
     */
    fun exportToJson(
        context: Context,
        messages: List<ChatMessageEntity>,
        sessionTitle: String
    ): Uri? {
        return try {
            val fileName = "chat_${dateFormat.format(Date())}.json"
            val file = File(context.cacheDir, fileName)

            FileWriter(file).use { writer ->
                writer.write("{\n")
                writer.write("  \"title\": \"${sessionTitle.replace("\"", "\\\"")}\",\n")
                writer.write("  \"exported_at\": \"${Date()}\",\n")
                writer.write("  \"messages\": [\n")

                messages.forEachIndexed { index, msg ->
                    writer.write("    {\n")
                    writer.write("      \"role\": \"${msg.role}\",\n")
                    writer.write("      \"content\": \"${msg.content.replace("\"", "\\\"").replace("\n", "\\n")}\",\n")
                    writer.write("      \"timestamp\": ${msg.timestamp}\n")
                    writer.write("    }")
                    if (index < messages.size - 1) writer.write(",")
                    writer.write("\n")
                }

                writer.write("  ]\n}")
            }

            getUriForFile(context, file)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Ekspor chat ke format teks biasa
     */
    fun exportToText(
        context: Context,
        messages: List<ChatMessageEntity>,
        sessionTitle: String
    ): Uri? {
        return try {
            val fileName = "chat_${dateFormat.format(Date())}.txt"
            val file = File(context.cacheDir, fileName)

            FileWriter(file).use { writer ->
                writer.write("$sessionTitle\n")
                writer.write("Diekspor: ${displayDateFormat.format(Date())}\n")
                writer.write("=".repeat(40) + "\n\n")

                messages.forEach { msg ->
                    val role = if (msg.role == "user") "KAMU" else "DABI"
                    val time = displayDateFormat.format(Date(msg.timestamp))
                    writer.write("[$role - $time]\n")
                    writer.write("${msg.content}\n\n")
                }
            }

            getUriForFile(context, file)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Buka intent share untuk file yang sudah diekspor
     */
    fun shareFile(context: Context, uri: Uri, mimeType: String = "text/plain") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Chat"))
    }

    private fun getUriForFile(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }
}
