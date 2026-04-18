package com.example.aichat.ui.splash

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.aichat.databinding.ActivitySplashBinding
import com.example.aichat.ui.chat.ChatActivity
import com.example.aichat.ui.lock.AppLockActivity
import com.example.aichat.utils.EncryptionManager
import com.example.aichat.utils.UserIdManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Splash screen yang ditampilkan saat pertama buka aplikasi
 * Menginisialisasi User ID dan mengecek App Lock
 */
@AndroidEntryPoint
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    @Inject lateinit var encryptionManager: EncryptionManager
    @Inject lateinit var userIdManager: UserIdManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        lifecycleScope.launch {
            // Inisialisasi User ID (buat baru jika belum ada)
            userIdManager.getUserId()

            // Animasi splash
            delay(1500)

            // Cek App Lock
            if (encryptionManager.isAppLockEnabled()) {
                startActivity(Intent(this@SplashActivity, AppLockActivity::class.java))
            } else {
                startActivity(Intent(this@SplashActivity, ChatActivity::class.java))
            }
            finish()
        }
    }
}
