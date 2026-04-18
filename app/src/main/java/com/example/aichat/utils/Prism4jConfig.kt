package com.example.aichat.utils

/**
 * File ini dibutuhkan oleh Prism4j annotation processor.
 * Bundler akan di-generate otomatis oleh kapt saat build.
 *
 * Jika build error terkait Prism4jGrammarLocator, jalankan:
 *   ./gradlew kaptDebugKotlin
 *
 * Bahasa yang di-support untuk syntax highlighting:
 * javascript, python, java, kotlin, html, css, json, sql,
 * bash, typescript, go, rust, c, cpp, php, ruby, yaml, xml
 */
object Prism4jConfig {
    val supportedLanguages = listOf(
        "javascript", "python", "java", "kotlin",
        "html", "css", "json", "sql", "bash",
        "typescript", "go", "rust", "c", "cpp",
        "php", "ruby", "markdown", "yaml", "xml"
    )
}
