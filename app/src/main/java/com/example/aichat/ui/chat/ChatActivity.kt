package com.example.aichat.ui.chat

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.SpeechRecognizer
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.aichat.R
import com.example.aichat.databinding.ActivityChatBinding
import com.example.aichat.ui.history.HistoryActivity
import com.example.aichat.ui.settings.SettingsActivity
import com.example.aichat.utils.MarkdownHelper
import com.example.aichat.utils.SpeechHelper
import com.example.aichat.utils.TtsHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatBinding
    @Inject lateinit var markdownHelper: MarkdownHelper
    @Inject lateinit var ttsHelper: TtsHelper

    private val viewModel: ChatViewModel by viewModels()
    private lateinit var chatAdapter: ChatAdapter
    private lateinit var speechHelper: SpeechHelper
    private lateinit var commandAdapter: CommandPaletteAdapter

    private val requestMicPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceInput()
        else Toast.makeText(this, "Izin mikrofon diperlukan", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        speechHelper = SpeechHelper(this)
        setupRecyclerView()
        setupCommandPalette()
        setupInputArea()
        setupToolbar()
        observeViewModel()

        intent.getStringExtra("session_id")?.let { viewModel.switchSession(it) }
    }

    private fun setupRecyclerView() {
        chatAdapter = ChatAdapter(
            markdownHelper = markdownHelper,
            onDeleteMessage = { viewModel.deleteMessage(it) },
            onRegenerateMessage = { viewModel.regenerateLastResponse() },
            onSpeakMessage = { speakText(it) }
        )
        binding.rvMessages.apply {
            adapter = chatAdapter
            layoutManager = LinearLayoutManager(this@ChatActivity).also { it.stackFromEnd = true }
        }
    }

    private fun setupCommandPalette() {
        commandAdapter = CommandPaletteAdapter { item ->
            handleSlashCommand(item.command)
            binding.etMessage.setText("")
            binding.commandPaletteContainer.visibility = View.GONE
        }
        binding.rvCommandPalette.apply {
            adapter = commandAdapter
            layoutManager = LinearLayoutManager(this@ChatActivity)
        }
    }

    private fun setupToolbar() {
        binding.btnNewChat.setOnClickListener { viewModel.startNewSession() }
        binding.btnHistory.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }
        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        binding.btnResetSession.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Reset Sesi")
                .setMessage("Konteks AI di server akan dihapus. Lanjutkan?")
                .setPositiveButton("Reset") { _, _ -> viewModel.resetSession() }
                .setNegativeButton("Batal", null).show()
        }
    }

    private fun setupInputArea() {
        binding.btnSend.setOnClickListener {
            val text = binding.etMessage.text.toString().trim()
            if (text.isNotEmpty()) {
                if (text.startsWith("/")) {
                    handleSlashCommand(text)
                } else {
                    viewModel.sendMessage(text)
                }
                binding.etMessage.setText("")
                binding.commandPaletteContainer.visibility = View.GONE
            }
        }

        binding.btnMic.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) startVoiceInput()
            else requestMicPermission.launch(Manifest.permission.RECORD_AUDIO)
        }

        binding.btnStop.setOnClickListener { viewModel.stopStreaming() }

        binding.etMessage.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val text = s?.toString() ?: ""
                if (text.startsWith("/")) {
                    commandAdapter.filter(text)
                    binding.commandPaletteContainer.visibility = View.VISIBLE
                } else {
                    binding.commandPaletteContainer.visibility = View.GONE
                }
            }
        })
    }

    private fun handleSlashCommand(command: String) {
        when {
            command.startsWith("/reset") -> viewModel.resetSession()
            command.startsWith("/clear") -> viewModel.clearCurrentMessages()
            command.startsWith("/voice") -> viewModel.toggleTts()
            command.startsWith("/new") -> viewModel.startNewSession()
            command.startsWith("/export") -> showExportDialog()
            command.startsWith("/key") -> startActivity(Intent(this, SettingsActivity::class.java))
            command.startsWith("/incognito") -> viewModel.toggleIncognito()
        }
    }

    private fun showExportDialog() {
        AlertDialog.Builder(this)
            .setTitle("Ekspor Chat")
            .setItems(arrayOf("Markdown (.md)", "JSON (.json)", "Teks (.txt)")) { _, which ->
                viewModel.exportChat(which, this)
            }
            .setNegativeButton("Batal", null).show()
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.uiState.collectLatest { state ->
                binding.progressLoading.visibility =
                    if (state.isLoading && !state.isStreaming) View.VISIBLE else View.GONE
                binding.btnStop.visibility = if (state.isStreaming) View.VISIBLE else View.GONE
                binding.btnSend.visibility = if (state.isStreaming) View.GONE else View.VISIBLE

                chatAdapter.streamingText = state.streamingText
                chatAdapter.isStreaming = state.isStreaming
                if (state.isStreaming && chatAdapter.itemCount > 0) {
                    chatAdapter.notifyItemChanged(chatAdapter.itemCount - 1)
                    scrollToBottom()
                }

                state.errorMessage?.let { showError(it); viewModel.clearError() }
                state.ttsTriggered?.let { speakText(it); viewModel.clearTtsTrigger() }
                if (state.showMenu) { showMainMenu(); viewModel.dismissMenu() }
            }
        }

        lifecycleScope.launch {
            viewModel.messages.collectLatest { messages ->
                chatAdapter.submitList(messages.toMutableList())
                if (messages.isNotEmpty()) scrollToBottom()
            }
        }

        lifecycleScope.launch {
            viewModel.events.collect { event ->
                when (event) {
                    is ChatEvent.ShowToast ->
                        Toast.makeText(this@ChatActivity, event.message, Toast.LENGTH_SHORT).show()
                    is ChatEvent.NavigateToSettings -> {
                        Toast.makeText(this@ChatActivity, event.reason, Toast.LENGTH_LONG).show()
                        startActivity(Intent(this@ChatActivity, SettingsActivity::class.java))
                    }
                    is ChatEvent.ScrollToBottom -> scrollToBottom()
                }
            }
        }
    }

    private fun startVoiceInput() {
        if (!speechHelper.isAvailable()) {
            Toast.makeText(this, "Speech recognition tidak tersedia", Toast.LENGTH_SHORT).show()
            return
        }
        binding.btnMic.setImageResource(R.drawable.ic_mic_active)
        binding.tvVoiceStatus.visibility = View.VISIBLE
        binding.tvVoiceStatus.text = "Mendengarkan..."

        speechHelper.startListening(object : SpeechHelper.SpeechCallback {
            override fun onReadyForSpeech() { runOnUiThread { binding.tvVoiceStatus.text = "Bicara sekarang..." } }
            override fun onBeginningOfSpeech() { runOnUiThread { binding.tvVoiceStatus.text = "Merekam..." } }
            override fun onResult(text: String) {
                runOnUiThread {
                    binding.etMessage.setText(text)
                    binding.etMessage.setSelection(text.length)
                    stopVoiceInput()
                }
            }
            override fun onError(errorCode: Int) {
                runOnUiThread {
                    val msg = when (errorCode) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Tidak terdengar. Coba lagi."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Timeout. Coba lagi."
                        else -> "Error voice input ($errorCode)"
                    }
                    Toast.makeText(this@ChatActivity, msg, Toast.LENGTH_SHORT).show()
                    stopVoiceInput()
                }
            }
            override fun onEndOfSpeech() { runOnUiThread { binding.tvVoiceStatus.text = "Memproses..." } }
        })
    }

    private fun stopVoiceInput() {
        speechHelper.stopListening()
        binding.btnMic.setImageResource(R.drawable.ic_mic)
        binding.tvVoiceStatus.visibility = View.GONE
    }

    private fun speakText(text: String) {
        val clean = text.replace(Regex("```[\\s\\S]*?```"), "").replace(Regex("[#*`_~]"), "").trim()
        if (clean.isEmpty()) return
        ttsHelper.speak(clean, object : TtsHelper.TtsCallback {
            override fun onStart() { runOnUiThread { binding.btnMic.setImageResource(R.drawable.ic_volume_up) } }
            override fun onComplete() { runOnUiThread { binding.btnMic.setImageResource(R.drawable.ic_mic) } }
            override fun onError(message: String) {
                runOnUiThread {
                    Toast.makeText(this@ChatActivity, "TTS: $message", Toast.LENGTH_SHORT).show()
                    binding.btnMic.setImageResource(R.drawable.ic_mic)
                }
            }
        })
    }

    private fun scrollToBottom() {
        val count = chatAdapter.itemCount
        if (count > 0) binding.rvMessages.smoothScrollToPosition(count - 1)
    }

    private fun showError(message: String) {
        binding.tvError.visibility = View.VISIBLE
        binding.tvError.text = message
        binding.tvError.postDelayed({ binding.tvError.visibility = View.GONE }, 4000)
    }

    private fun showMainMenu() {
        AlertDialog.Builder(this)
            .setTitle("Menu Dabi")
            .setItems(arrayOf("Reset Sesi", "Ekspor Chat", "Pengaturan", "Tentang")) { _, which ->
                when (which) {
                    0 -> viewModel.resetSession()
                    1 -> showExportDialog()
                    2 -> startActivity(Intent(this, SettingsActivity::class.java))
                    3 -> AlertDialog.Builder(this)
                        .setTitle("Tentang Dabi AI")
                        .setMessage("Dabi AI v1.0\nPowered by termai.cc")
                        .setPositiveButton("Tutup", null).show()
                }
            }.show()
    }

    override fun onDestroy() {
        super.onDestroy()
        speechHelper.destroy()
        ttsHelper.stopSpeaking()
    }
}
