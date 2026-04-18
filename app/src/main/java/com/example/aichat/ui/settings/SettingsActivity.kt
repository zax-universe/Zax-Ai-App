package com.example.aichat.ui.settings

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.aichat.data.api.TtsVoice
import com.example.aichat.databinding.ActivitySettingsBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Activity untuk pengaturan aplikasi:
 * - API Key management
 * - Nama AI & User
 * - System prompt
 * - TTS settings
 * - App lock
 */
@AndroidEntryPoint
class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private val viewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupApiKeySection()
        setupAiSection()
        setupTtsSection()
        setupAppLockSection()
        loadCurrentSettings()
        observeViewModel()
    }

    private fun setupToolbar() {
        binding.btnBack.setOnClickListener { finish() }
    }

    private fun loadCurrentSettings() {
        viewModel.loadSettings()
    }

    private fun setupApiKeySection() {
        // Test API Key
        binding.btnTestKey.setOnClickListener {
            val key = binding.etApiKey.text.toString().trim()
            if (key.isEmpty()) {
                Toast.makeText(this, "Masukkan API Key terlebih dahulu", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            viewModel.testApiKey(key)
        }

        // Simpan API Key
        binding.btnSaveApiKey.setOnClickListener {
            val key = binding.etApiKey.text.toString().trim()
            if (key.isEmpty()) {
                Toast.makeText(this, "API Key tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            viewModel.saveApiKey(key)
            Toast.makeText(this, "API Key tersimpan", Toast.LENGTH_SHORT).show()
        }

        // Reset ke default
        binding.btnResetKey.setOnClickListener {
            binding.etApiKey.setText("Bell409")
            viewModel.saveApiKey("Bell409")
            Toast.makeText(this, "API Key direset ke default", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupAiSection() {
        // Simpan pengaturan AI
        binding.btnSaveAiSettings.setOnClickListener {
            val aiName = binding.etAiName.text.toString().trim().ifEmpty { "Dabi" }
            val userName = binding.etUserName.text.toString().trim().ifEmpty { "User" }
            val ownerName = binding.etOwnerName.text.toString().trim().ifEmpty { "yumi" }
            val systemPrompt = binding.etSystemPrompt.text.toString().trim()

            viewModel.saveAiSettings(aiName, userName, ownerName, systemPrompt)
            Toast.makeText(this, "Pengaturan AI disimpan", Toast.LENGTH_SHORT).show()
        }

        // Reset system prompt
        binding.btnResetPrompt.setOnClickListener {
            binding.etSystemPrompt.setText(
                com.example.aichat.data.api.ChatRequest.DEFAULT_SYSTEM_PROMPT
            )
        }
    }

    private fun setupTtsSection() {
        // Toggle TTS
        binding.switchTts.setOnCheckedChangeListener { _, isChecked ->
            viewModel.saveTtsEnabled(isChecked)
            binding.ttsSettingsGroup.visibility = if (isChecked) View.VISIBLE else View.GONE
        }

        // Dropdown pilih suara
        val voiceAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, TtsVoice.allVoices)
        binding.spinnerVoice.adapter = voiceAdapter

        // Slider kecepatan suara
        binding.sliderTtsSpeed.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                binding.tvTtsSpeed.text = String.format("%.1fx", value)
                viewModel.saveTtsSpeed(value)
            }
        }

        // Simpan pengaturan TTS
        binding.btnSaveTts.setOnClickListener {
            val selectedVoice = binding.spinnerVoice.selectedItem.toString()
            val speed = binding.sliderTtsSpeed.value
            viewModel.saveTtsSettings(selectedVoice, speed)
            Toast.makeText(this, "Pengaturan suara disimpan", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupAppLockSection() {
        binding.switchAppLock.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                // Tampilkan dialog set PIN
                showSetPinDialog()
            } else {
                viewModel.saveAppLockEnabled(false)
            }
        }
    }

    private fun showSetPinDialog() {
        val dialogView = layoutInflater.inflate(com.example.aichat.R.layout.dialog_set_pin, null)
        val etPin = dialogView.findViewById<android.widget.EditText>(com.example.aichat.R.id.etPin)
        val etPinConfirm = dialogView.findViewById<android.widget.EditText>(com.example.aichat.R.id.etPinConfirm)

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Set PIN")
            .setView(dialogView)
            .setPositiveButton("Simpan") { _, _ ->
                val pin = etPin.text.toString()
                val pinConfirm = etPinConfirm.text.toString()
                if (pin.length < 4) {
                    Toast.makeText(this, "PIN minimal 4 digit", Toast.LENGTH_SHORT).show()
                    binding.switchAppLock.isChecked = false
                } else if (pin != pinConfirm) {
                    Toast.makeText(this, "PIN tidak cocok", Toast.LENGTH_SHORT).show()
                    binding.switchAppLock.isChecked = false
                } else {
                    viewModel.saveAppLock(pin)
                    Toast.makeText(this, "App lock diaktifkan", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal") { _, _ ->
                binding.switchAppLock.isChecked = false
            }
            .show()
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.uiState.collectLatest { state ->
                // Isi field dengan data tersimpan
                binding.etApiKey.setText(state.apiKey)
                binding.etAiName.setText(state.aiName)
                binding.etUserName.setText(state.userName)
                binding.etOwnerName.setText(state.ownerName)
                binding.etSystemPrompt.setText(state.systemPrompt)
                binding.switchTts.isChecked = state.ttsEnabled
                binding.ttsSettingsGroup.visibility = if (state.ttsEnabled) View.VISIBLE else View.GONE
                binding.sliderTtsSpeed.value = state.ttsSpeed
                binding.tvTtsSpeed.text = String.format("%.1fx", state.ttsSpeed)
                binding.switchAppLock.isChecked = state.appLockEnabled

                // Set spinner voice
                val voiceIndex = TtsVoice.allVoices.indexOf(state.selectedVoice)
                if (voiceIndex >= 0) binding.spinnerVoice.setSelection(voiceIndex)

                // Tampilkan info API Key
                state.keyInfo?.let { info ->
                    binding.tvKeyInfo.visibility = View.VISIBLE
                    binding.tvKeyInfo.text = buildString {
                        append("Plan: ${info.plan?.uppercase()}\n")
                        append("Limit: ${info.limit}\n")
                        append("Terpakai: ${info.usage}\n")
                        append("Sisa: ${info.remaining}\n")
                        append("Expired: ${info.expired}")
                    }
                } ?: run { binding.tvKeyInfo.visibility = View.GONE }

                // Status test key
                state.testKeyStatus?.let { status ->
                    Toast.makeText(this@SettingsActivity, status, Toast.LENGTH_LONG).show()
                    viewModel.clearTestStatus()
                }

                // Loading state
                binding.progressSettings.visibility = if (state.isLoading) View.VISIBLE else View.GONE
            }
        }
    }
}
