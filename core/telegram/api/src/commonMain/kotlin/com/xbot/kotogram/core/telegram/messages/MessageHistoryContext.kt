package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.LoadedList
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.Message
import kotlinx.coroutines.flow.StateFlow

// Adapted from Postbox's MessageHistoryView: a history, newest first, opened at an anchor and paged both ways.
interface MessageHistoryContext : AutoCloseable {
    val messages: StateFlow<LoadedList<Message>>

    val anchorMessageId: StateFlow<Long?>

    val readState: StateFlow<MessageReadState>

    val hasEarlier: StateFlow<Boolean>

    val hasLater: StateFlow<Boolean>

    suspend fun loadEarlier(): Either<TelegramError, Unit>

    suspend fun loadLater(): Either<TelegramError, Unit>
}
