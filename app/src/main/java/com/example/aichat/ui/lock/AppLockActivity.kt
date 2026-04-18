package com.example.aichat.ui.lock

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.example.aichat.databinding.ActivityAppLockBinding
import com.example.aichat.ui.chat.ChatActivity
import com.example.aichat.utils.EncryptionManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Activity untuk mengunci aplikasi dengan PIN atau Fingerprint
 */
@AndroidEntryPoint
class AppLockActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAppLockBinding

    @Inject lateinit var encryptionManager: EncryptionManager

    private val pinBuilder = StringBuilder()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAppLockBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupPinPad()
        checkBiometric()
    }

    private fun setupPinPad() {
        // Tombol angka 0-9
        val numButtons = listOf(
            binding.btn0, binding.btn1, binding.btn2, binding.btn3,
            binding.btn4, binding.btn5, binding.btn6, binding.btn7,
            binding.btn8, binding.btn9
        )

        numButtons.forEachIndexed { index, button ->
            button.setOnClickListener {
                if (pinBuilder.length < 6) {
                    pinBuilder.append(index)
                    updatePinDisplay()
                    if (pinBuilder.length >= 4) {
                        verifyPin()
                    }
                }
            }
        }

        // Tombol hapus
        binding.btnBackspace.setOnClickListener {
            if (pinBuilder.isNotEmpty()) {
                pinBuilder.deleteCharAt(pinBuilder.length - 1)
                updatePinDisplay()
            }
        }
    }

    private fun updatePinDisplay() {
        val dots = "● ".repeat(pinBuilder.length) + "○ ".repeat(4 - pinBuilder.length)
        binding.tvPinDots.text = dots.trim()
    }

    private fun verifyPin() {
        val inputPin = pinBuilder.toString()
        if (encryptionManager.verifyPin(inputPin)) {
            navigateToChat()
        } else {
            binding.tvPinError.text = "PIN salah, coba lagi"
            pinBuilder.clear()
            updatePinDisplay()
        }
    }

    private fun checkBiometric() {
        val biometricManager = BiometricManager.from(this)
        if (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            == BiometricManager.BIOMETRIC_SUCCESS) {
            showBiometricPrompt()
        }
    }

    private fun showBiometricPrompt() {
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    navigateToChat()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    // Fallback ke PIN jika biometrik gagal
                    Toast.makeText(this@AppLockActivity, "Gunakan PIN", Toast.LENGTH_SHORT).show()
                }
            })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Buka Kunci Dabi")
            .setSubtitle("Gunakan sidik jari untuk masuk")
            .setNegativeButtonText("Gunakan PIN")
            .build()

        biometricPrompt.authenticate(promptInfo)
    }

    private fun navigateToChat() {
        startActivity(Intent(this, ChatActivity::class.java))
        finish()
    }

    // Blokir tombol back agar user tidak bisa bypass lock
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Do nothing - tidak bisa kembali dari lock screen
    }
}
