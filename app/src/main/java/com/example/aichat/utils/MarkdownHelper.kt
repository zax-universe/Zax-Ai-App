package com.example.aichat.utils

import android.content.Context
import android.widget.TextView
import io.noties.markwon.Markwon
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.ext.tasklist.TaskListPlugin
import io.noties.markwon.html.HtmlPlugin
import io.noties.markwon.syntax.Prism4jThemeDarkula
import io.noties.markwon.syntax.SyntaxHighlightPlugin
import io.noties.prism4j.Prism4j
import io.noties.prism4j.annotations.PrismBundle
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Anotasi untuk mendaftarkan bahasa pemrograman yang di-support
 * Prism4j akan generate bundler untuk bahasa-bahasa ini
 */
@PrismBundle(
    include = [
        "javascript", "python", "java", "kotlin", "html", "css",
        "json", "sql", "bash", "typescript", "go", "rust",
        "c", "cpp", "php", "ruby", "markdown", "yaml", "xml"
    ],
    grammarLocatorDef = ".Prism4jGrammarLocator"
)
class GrammarLocator

/**
 * Helper untuk merender teks Markdown di TextView
 * Menggunakan library Markwon dengan plugin syntax highlighting
 */
@Singleton
class MarkdownHelper @Inject constructor() {

    private var markwon: Markwon? = null

    /**
     * Inisialisasi Markwon dengan semua plugin yang dibutuhkan
     */
    private fun getMarkwon(context: Context): Markwon {
        if (markwon == null) {
            val prism4j = Prism4j(Prism4jGrammarLocator())

            markwon = Markwon.builder(context)
                // Plugin strikethrough (~~teks~~)
                .usePlugin(StrikethroughPlugin.create())
                // Plugin tabel
                .usePlugin(TablePlugin.create(context))
                // Plugin tasklist (- [x] item)
                .usePlugin(TaskListPlugin.create(context))
                // Plugin HTML basic
                .usePlugin(HtmlPlugin.create())
                // Plugin syntax highlighting dengan tema Darkula
                .usePlugin(
                    SyntaxHighlightPlugin.create(
                        prism4j,
                        Prism4jThemeDarkula.create()
                    )
                )
                .build()
        }
        return markwon!!
    }

    /**
     * Render markdown ke TextView
     * @param textView TextView target
     * @param markdown Teks markdown yang akan dirender
     */
    fun render(textView: TextView, markdown: String) {
        getMarkwon(textView.context).setMarkdown(textView, markdown)
    }

    /**
     * Cek apakah teks mengandung blok kode
     */
    fun hasCodeBlock(text: String): Boolean {
        return text.contains("```")
    }

    /**
     * Ekstrak semua blok kode dari teks markdown
     * @return List of Pair(language, code)
     */
    fun extractCodeBlocks(text: String): List<Pair<String, String>> {
        val codeBlocks = mutableListOf<Pair<String, String>>()
        val pattern = Regex("```(\\w*)\\n([\\s\\S]*?)```")
        val matches = pattern.findAll(text)

        for (match in matches) {
            val language = match.groupValues[1].ifEmpty { "text" }
            val code = match.groupValues[2].trimEnd()
            codeBlocks.add(Pair(language, code))
        }

        return codeBlocks
    }

    /**
     * Ekstrak semua teks biasa (tanpa blok kode) dari markdown
     */
    fun extractTextOnly(text: String): String {
        return text.replace(Regex("```[\\s\\S]*?```"), "[blok kode]").trim()
    }
}
