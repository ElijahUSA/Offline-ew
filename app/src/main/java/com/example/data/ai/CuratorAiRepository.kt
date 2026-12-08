package com.example.data.ai

import com.example.data.model.CatalogueWork

enum class ChatRole {
    USER,
    ASSISTANT,
}

enum class CuratorMode(
    val label: String,
    val badge: String,
    val description: String,
) {
    QUICK_LOOKUP(
        label = "Quick Lookup",
        badge = "LOW-LATENCY",
        description = "Fast inventory answers, reference lookups, and missing-field audits",
    ),
    DEEP_CURATOR(
        label = "Curatorial Notes",
        badge = "DETAILED",
        description = "Multi-turn provenance drafting, series analysis, and estate summaries",
    ),
}

data class ChatMessage(
    val id: String,
    val role: ChatRole,
    val text: String,
    val mode: CuratorMode,
    val latencyMs: Long? = null,
    val isPlaceholder: Boolean = false,
    val referencedCodes: List<String> = emptyList(),
)

/**
 * Single repository boundary for curatorial chat and low-latency responses.
 * Currently backed by PlaceholderCuratorAiRepository (100% offline).
 * Swap in a Firebase AI Logic implementation when Firebase is enabled.
 */
interface CuratorAiRepository {
    suspend fun sendMessage(
        prompt: String,
        history: List<ChatMessage>,
        mode: CuratorMode,
        works: List<CatalogueWork>,
        focusedWork: CatalogueWork?,
    ): ChatMessage
}
