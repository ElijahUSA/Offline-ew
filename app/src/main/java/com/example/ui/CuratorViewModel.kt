package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.ChatMessage
import com.example.data.ai.ChatRole
import com.example.data.ai.CuratorAiRepository
import com.example.data.ai.CuratorMode
import com.example.data.model.CatalogueWork
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class CuratorUiState(
    val messages: List<ChatMessage> = emptyList(),
    val mode: CuratorMode = CuratorMode.QUICK_LOOKUP,
    val focusedWorkRef: String? = null,
    val isResponding: Boolean = false,
)

class CuratorViewModel(
    private val aiRepository: CuratorAiRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CuratorUiState(
            messages = listOf(
                ChatMessage(
                    id = "welcome-msg",
                    role = ChatRole.ASSISTANT,
                    text = "[Offline Placeholder · Curatorial Assistant]\n\n" +
                        "Ready to help inspect the Ejay Weiss estate catalogue with zero network connectivity. " +
                        "Switch between Quick Lookup for low-latency inventory audits or Curatorial Notes for drafting provenance entries.",
                    mode = CuratorMode.QUICK_LOOKUP,
                    isPlaceholder = true,
                ),
            ),
        ),
    )
    val uiState: StateFlow<CuratorUiState> = _uiState.asStateFlow()

    fun setMode(mode: CuratorMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun setFocusedWork(referenceCode: String?) {
        _uiState.update { it.copy(focusedWorkRef = referenceCode) }
    }

    fun clearConversation() {
        _uiState.update { current ->
            current.copy(
                messages = listOf(
                    ChatMessage(
                        id = UUID.randomUUID().toString(),
                        role = ChatRole.ASSISTANT,
                        text = "[Offline Placeholder · ${current.mode.label}]\n\nConversation cleared. Ask about any reference code, series, valuation, or missing catalogue fields.",
                        mode = current.mode,
                        isPlaceholder = true,
                    ),
                ),
            )
        }
    }

    fun sendMessage(prompt: String, allWorks: List<CatalogueWork>) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() || _uiState.value.isResponding) return

        val mode = _uiState.value.mode
        val focusedWork = _uiState.value.focusedWorkRef?.let { ref ->
            allWorks.firstOrNull { it.referenceCode == ref }
        }
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = ChatRole.USER,
            text = trimmed,
            mode = mode,
        )
        val historySnapshot = _uiState.value.messages
        _uiState.update { it.copy(messages = it.messages + userMsg, isResponding = true) }

        viewModelScope.launch {
            val reply = aiRepository.sendMessage(
                prompt = trimmed,
                history = historySnapshot,
                mode = mode,
                works = allWorks,
                focusedWork = focusedWork,
            )
            _uiState.update { current ->
                current.copy(
                    messages = current.messages + reply,
                    isResponding = false,
                )
            }
        }
    }

    class Factory(private val aiRepository: CuratorAiRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CuratorViewModel(aiRepository) as T
    }
}
