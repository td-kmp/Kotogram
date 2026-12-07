package com.xbot.kotogram.core.telegram.messages

import com.jamal_aliev.paginator.core.page.PaginatorUiState
import io.xbot.tdlib.api.Message
import kotlinx.coroutines.flow.StateFlow

// Adapted from Postbox's MessageHistoryView: a history, newest first, opened at an anchor and paged both ways.
interface MessageHistoryContext : AutoCloseable {
    val state: StateFlow<PaginatorUiState<Message>>

    val anchorMessageId: StateFlow<Long?>

    val readState: StateFlow<MessageReadState>

    val hasEarlier: StateFlow<Boolean>

    val hasLater: StateFlow<Boolean>

    suspend fun loadEarlier()

    suspend fun loadLater()
}
