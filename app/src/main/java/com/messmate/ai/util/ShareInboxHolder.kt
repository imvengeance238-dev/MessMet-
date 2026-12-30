package com.messmate.ai.util

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class IncomingSharePayload(
    val uri: Uri? = null,
    val mimeType: String = "*/*",
    val text: String? = null,
    val displayName: String = "Shared file"
)

enum class ShareDestination {
    CHAT,
    AI_CHAT
}

/**
 * Holds incoming Android ACTION_SEND share payloads until the user chooses
 * whether to forward the item to Chat (Member/Admin) or AI Mate.
 */
object ShareInboxHolder {
    private val _pendingShare = MutableStateFlow<IncomingSharePayload?>(null)
    val pendingShare: StateFlow<IncomingSharePayload?> = _pendingShare.asStateFlow()

    private val _chosenDestination = MutableStateFlow<ShareDestination?>(null)
    val chosenDestination: StateFlow<ShareDestination?> = _chosenDestination.asStateFlow()

    fun submitIncoming(payload: IncomingSharePayload) {
        _pendingShare.value = payload
        _chosenDestination.value = null
    }

    fun selectDestination(dest: ShareDestination) {
        _chosenDestination.value = dest
    }

    fun consumeAll(): Pair<IncomingSharePayload?, ShareDestination?> {
        val out = _pendingShare.value to _chosenDestination.value
        _pendingShare.value = null
        _chosenDestination.value = null
        return out
    }

    fun clear() {
        _pendingShare.value = null
        _chosenDestination.value = null
    }
}
