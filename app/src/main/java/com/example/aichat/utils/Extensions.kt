package com.example.aichat.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Extension functions yang digunakan di seluruh proyek
 */

// ============================================================
// VIEW EXTENSIONS
// ============================================================

fun View.show() { visibility = View.VISIBLE }
fun View.hide() { visibility = View.GONE }
fun View.invisible() { visibility = View.INVISIBLE }

fun View.toggleVisibility() {
    visibility = if (visibility == View.VISIBLE) View.GONE else View.VISIBLE
}

fun View.hideKeyboard() {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    imm.hideSoftInputFromWindow(windowToken, 0)
}

fun View.showKeyboard() {
    requestFocus()
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    imm.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
}

// ============================================================
// CONTEXT EXTENSIONS
// ============================================================

fun Context.showToast(message: String, duration: Int = Toast.LENGTH_SHORT) {
    Toast.makeText(this, message, duration).show()
}

fun Context.copyToClipboard(text: String, label: String = "text") {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, text)
    clipboard.setPrimaryClip(clip)
}

// ============================================================
// STRING EXTENSIONS
// ============================================================

/**
 * Cek apakah string mengandung blok kode markdown
 */
fun String.hasCodeBlock(): Boolean = contains("```")

/**
 * Bersihkan teks dari format markdown untuk TTS
 */
fun String.cleanForTts(): String {
    return this
        .replace(Regex("```[\\s\\S]*?```"), "") // Hapus code block
        .replace(Regex("`[^`]+`"), "")           // Hapus inline code
        .replace(Regex("[#*_~]"), "")             // Hapus simbol markdown
        .replace(Regex("\\[([^\\]]+)\\]\\([^)]+\\)"), "$1") // Link → teks saja
        .replace(Regex("\\n{3,}"), "\n\n")        // Normalisasi baris kosong
        .trim()
}

/**
 * Ambil maksimal n karakter pertama, dengan ellipsis jika terpotong
 */
fun String.truncate(maxLength: Int, ellipsis: String = "..."): String {
    return if (length <= maxLength) this
    else take(maxLength - ellipsis.length) + ellipsis
}

// ============================================================
// FLOW EXTENSIONS
// ============================================================

/**
 * Collect flow dengan lifecycle awareness
 */
fun <T> Flow<T>.collectWithLifecycle(
    lifecycleOwner: LifecycleOwner,
    action: suspend (T) -> Unit
) {
    lifecycleOwner.lifecycleScope.launch {
        collect { action(it) }
    }
}

// ============================================================
// NUMBER EXTENSIONS
// ============================================================

fun Long.toReadableTime(): String {
    val now = System.currentTimeMillis()
    val diff = now - this
    return when {
        diff < 60_000 -> "Baru saja"
        diff < 3_600_000 -> "${diff / 60_000} menit lalu"
        diff < 86_400_000 -> "${diff / 3_600_000} jam lalu"
        diff < 604_800_000 -> "${diff / 86_400_000} hari lalu"
        else -> {
            val sdf = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale("id"))
            sdf.format(java.util.Date(this))
        }
    }
}
