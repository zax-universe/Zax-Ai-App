package com.example.aichat

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application class utama
 * Diinisialisasi oleh Hilt untuk dependency injection
 */
@HiltAndroidApp
class AiChatApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Inisialisasi global bisa ditambahkan di sini
    }
}
