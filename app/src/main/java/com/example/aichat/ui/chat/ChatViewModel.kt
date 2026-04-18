package com.example.aichat.ui.chat

import android.content.Context
import android.widget.Toast
import androidx.lifecycle.*
import com.example.aichat.data.api.ApiCommand
import com.example.aichat.data.local.ChatMessageEntity
import com.example.aichat.data.local.ChatSessionEntity
import com.example.aichat.data.repository.ApiResult
import com.example.aichat.data.repository.ChatRepository
import com.example.aichat.utils.EncryptionManager
import com.example.aichat.utils.ExportHelper
import com.example.aichat.utils.UserIdManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatUiState(
    val isLoading: Boolean = false,
    val isStreaming: Boolean = false,
    val streamingText: String = "",
    val errorMessage: String? = null,
    val ttsTriggered: String? = null,
    val showMenu: Boolean = false,
    val currentSessionId: String? = null,
    val isIncognito: Boolean = false
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val encryptionManager: EncryptionManager,
    private val userIdManager: UserIdManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val _currentSessionId = MutableStateFlow<String?>(null)

    val messages: Flow<List<ChatMessageEntity>> = _currentSessionId
        .filterNotNull()
        .flatMapLatest { chatRepository.getMessagesBySession(it) }

    val allSessions: Flow<List<ChatSessionEntity>> = chatRepository.getAllActiveSessions()

    private val _events = MutableSharedFlow<ChatEvent>()
    val events: SharedFlow<ChatEvent> = _events.asSharedFlow()

    init { startNewSession() }

    fun startNewSession() {
        viewModelScope.launch {
            val sessionId = chatRepository.createNewSession()
            _currentSessionId.value = sessionId
            _uiState.update { it.copy(currentSessionId = sessionId, errorMessage = null) }
        }
    }

    fun switchSession(sessionId: String) {
        _currentSessionId.value = sessionId
        _uiState.update { it.copy(currentSessionId = sessionId) }
    }

    fun sendMessage(text: String) {
        val sessionId = _currentSessionId.value ?: return
        if (text.isBlank()) return

        viewModelScope.launch {
            // Simpan pesan user
            if (!_uiState.value.isIncognito) {
                chatRepository.saveMessage(sessionId, "user", text)
                val msgs = chatRepository.getMessagesBySession(sessionId).first()
                if (msgs.size <= 1) chatRepository.updateSessionTitle(sessionId, text)
            }

            _uiState.update { it.copy(isLoading = true, errorMessage = null, streamingText = "") }

            when (val result = chatRepository.sendMessage(text, sessionId)) {
                is ApiResult.Success -> {
                    val data = result.data.data
                    val responseText = data?.msg ?: "Maaf, tidak ada respons."
                    val cmd = data?.cmd

                    simulateStreaming(responseText) {
                        viewModelScope.launch {
                            if (!_uiState.value.isIncognito) {
                                chatRepository.saveMessage(sessionId, "assistant", responseText, cmd)
                            }
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    isStreaming = false,
                                    streamingText = "",
                                    ttsTriggered = if (
                                        cmd == ApiCommand.VOICE || encryptionManager.isTtsEnabled()
                                    ) responseText else null,
                                    showMenu = cmd == ApiCommand.MENU
                                )
                            }
                        }
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, isStreaming = false, errorMessage = result.message) }
                    if (!_uiState.value.isIncognito) {
                        chatRepository.saveMessage(sessionId, "assistant", "Terjadi kesalahan: ${result.message}")
                    }
                    if (result.code == 401) _events.emit(ChatEvent.NavigateToSettings("API Key tidak valid"))
                }
                else -> {}
            }
        }
    }

    private fun simulateStreaming(fullText: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isStreaming = true) }
            val sb = StringBuilder()
            var i = 0
            while (i < fullText.length) {
                if (!_uiState.value.isStreaming) break
                val end = minOf(i + 3, fullText.length)
                sb.append(fullText.substring(i, end))
                _uiState.update { it.copy(streamingText = sb.toString()) }
                i = end
                kotlinx.coroutines.delay(18L)
            }
            onComplete()
        }
    }

    fun stopStreaming() {
        _uiState.update { it.copy(isStreaming = false, isLoading = false) }
    }

    fun resetSession() {
        val sessionId = _currentSessionId.value ?: return
        viewModelScope.launch {
            chatRepository.resetSession(sessionId)
            chatRepository.deleteAllMessagesInSession(sessionId)
            _events.emit(ChatEvent.ShowToast("Sesi chat direset"))
        }
    }

    fun clearCurrentMessages() {
        val sessionId = _currentSessionId.value ?: return
        viewModelScope.launch {
            chatRepository.deleteAllMessagesInSession(sessionId)
        }
    }

    fun deleteMessage(messageId: Long) {
        viewModelScope.launch { chatRepository.deleteMessage(messageId) }
    }

    fun regenerateLastResponse() {
        val sessionId = _currentSessionId.value ?: return
        viewModelScope.launch {
            val messageList = chatRepository.getMessagesBySession(sessionId).first()
            val lastAssistant = messageList.lastOrNull { it.role == "assistant" }
            lastAssistant?.let { chatRepository.deleteMessage(it.id) }
            val lastUser = messageList.lastOrNull { it.role == "user" }
            lastUser?.let { sendMessage(it.content) }
        }
    }

    fun toggleTts() {
        val current = encryptionManager.isTtsEnabled()
        encryptionManager.saveTtsEnabled(!current)
        viewModelScope.launch {
            _events.emit(ChatEvent.ShowToast(if (!current) "TTS diaktifkan" else "TTS dinonaktifkan"))
        }
    }

    fun toggleIncognito() {
        val current = _uiState.value.isIncognito
        encryptionManager.saveIncognitoMode(!current)
        _uiState.update { it.copy(isIncognito = !current) }
        viewModelScope.launch {
            _events.emit(ChatEvent.ShowToast(if (!current) "Mode incognito aktif" else "Mode incognito nonaktif"))
        }
    }

    fun exportChat(format: Int, context: Context) {
        val sessionId = _currentSessionId.value ?: return
        viewModelScope.launch {
            val messages = chatRepository.getMessagesBySession(sessionId).first()
            val session = chatRepository.getSessionById(sessionId)
            val title = session?.title ?: "Chat Export"

            val uri = when (format) {
                0 -> ExportHelper.exportToMarkdown(context, messages, title)
                1 -> ExportHelper.exportToJson(context, messages, title)
                2 -> ExportHelper.exportToText(context, messages, title)
                else -> null
            }

            if (uri != null) {
                val mime = when (format) {
                    0 -> "text/markdown"
                    1 -> "application/json"
                    else -> "text/plain"
                }
                ExportHelper.shareFile(context, uri, mime)
            } else {
                _events.emit(ChatEvent.ShowToast("Gagal mengekspor chat"))
            }
        }
    }

    fun dismissMenu() { _uiState.update { it.copy(showMenu = false) } }
    fun clearTtsTrigger() { _uiState.update { it.copy(ttsTriggered = null) } }
    fun clearError() { _uiState.update { it.copy(errorMessage = null) } }
}

sealed class ChatEvent {
    data class ShowToast(val message: String) : ChatEvent()
    data class NavigateToSettings(val reason: String) : ChatEvent()
    object ScrollToBottom : ChatEvent()
}
