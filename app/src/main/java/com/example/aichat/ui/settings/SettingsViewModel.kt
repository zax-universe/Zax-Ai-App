package com.example.aichat.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aichat.data.api.KeyData
import com.example.aichat.data.repository.ApiResult
import com.example.aichat.data.repository.ChatRepository
import com.example.aichat.utils.EncryptionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val apiKey: String = "",
    val aiName: String = "Dabi",
    val userName: String = "User",
    val ownerName: String = "yumi",
    val systemPrompt: String = "",
    val ttsEnabled: Boolean = false,
    val selectedVoice: String = "dabi",
    val ttsSpeed: Float = 0.9f,
    val appLockEnabled: Boolean = false,
    val keyInfo: KeyData? = null,
    val testKeyStatus: String? = null,
    val isLoading: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val encryptionManager: EncryptionManager,
    private val chatRepository: ChatRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun loadSettings() {
        _uiState.update {
            it.copy(
                apiKey = encryptionManager.getApiKey(),
                aiName = encryptionManager.getAiName(),
                userName = encryptionManager.getUserName(),
                ownerName = encryptionManager.getOwnerName(),
                systemPrompt = encryptionManager.getSystemPrompt(),
                ttsEnabled = encryptionManager.isTtsEnabled(),
                selectedVoice = encryptionManager.getSelectedVoice(),
                ttsSpeed = encryptionManager.getTtsSpeed(),
                appLockEnabled = encryptionManager.isAppLockEnabled()
            )
        }
    }

    fun saveApiKey(key: String) {
        encryptionManager.saveApiKey(key)
        _uiState.update { it.copy(apiKey = key) }
    }

    fun testApiKey(key: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val result = chatRepository.checkApiKey(key)) {
                is ApiResult.Success -> {
                    val data = result.data.data
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            keyInfo = data,
                            testKeyStatus = if (result.data.status) "API Key valid!" else "API Key tidak valid"
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            testKeyStatus = "Gagal: ${result.message}"
                        )
                    }
                }
                else -> {}
            }
        }
    }

    fun saveAiSettings(aiName: String, userName: String, ownerName: String, systemPrompt: String) {
        encryptionManager.saveAiName(aiName)
        encryptionManager.saveUserName(userName)
        encryptionManager.saveOwnerName(ownerName)
        encryptionManager.saveSystemPrompt(systemPrompt)
        _uiState.update { it.copy(aiName = aiName, userName = userName, ownerName = ownerName, systemPrompt = systemPrompt) }
    }

    fun saveTtsEnabled(enabled: Boolean) {
        encryptionManager.saveTtsEnabled(enabled)
        _uiState.update { it.copy(ttsEnabled = enabled) }
    }

    fun saveTtsSettings(voice: String, speed: Float) {
        encryptionManager.saveSelectedVoice(voice)
        encryptionManager.saveTtsSpeed(speed)
        _uiState.update { it.copy(selectedVoice = voice, ttsSpeed = speed) }
    }

    fun saveTtsSpeed(speed: Float) {
        encryptionManager.saveTtsSpeed(speed)
    }

    fun saveAppLock(pin: String) {
        encryptionManager.saveAppLockEnabled(true)
        encryptionManager.saveAppLockPin(pin)
        _uiState.update { it.copy(appLockEnabled = true) }
    }

    fun saveAppLockEnabled(enabled: Boolean) {
        encryptionManager.saveAppLockEnabled(enabled)
        _uiState.update { it.copy(appLockEnabled = enabled) }
    }

    fun clearTestStatus() {
        _uiState.update { it.copy(testKeyStatus = null) }
    }
}
