package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.adding
import com.xbot.kotogram.core.telegram.extensions.removing
import io.xbot.tdlib.api.CallDiscardReasonDeclined
import io.xbot.tdlib.api.CallDiscardReasonMissed
import io.xbot.tdlib.api.FoundMessages
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageCall
import io.xbot.tdlib.api.MessageGroupCall
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateCall
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateMessageContent
import io.xbot.tdlib.api.UpdateNewMessage
import kotlinx.collections.immutable.PersistentMap

// Adapted from TelegramCore's CallList: a new call joins the history, a changed one is replaced, a deleted one leaves.
internal object CallsReducer : SliceReducer<CallsState>(
    AccountState::calls,
    { state, calls -> state.copy(calls = calls) },
) {
    override fun reduce(
        slice: CallsState,
        update: Update,
    ): CallsState = when (update) {
        is UpdateCall -> slice.copy(calls = slice.calls.putting(update.call.id, update.call))

        is UpdateNewMessage -> slice.withNewMessage(update.message)

        is UpdateMessageContent -> slice.withHistory { _, found -> found.withContent(update) }

        is UpdateDeleteMessages -> if (update.isPermanent) {
            slice.withHistory { _, found -> found.removing(update.chatId, update.messageIds) }
        } else {
            slice
        }

        else -> slice
    }

    private fun CallsState.withNewMessage(message: Message): CallsState = if (message.isCall()) {
        withHistory { onlyMissed, found -> if (!onlyMissed || message.isMissedCall()) found.adding(message) else found }
    } else {
        this
    }

    private fun CallsState.withHistory(transform: (Boolean, FoundMessages) -> FoundMessages): CallsState {
        val edited = callMessages.editing(transform)
        return if (edited === callMessages) this else copy(callMessages = edited)
    }

    private fun Message.isCall(): Boolean = content is MessageCall || content is MessageGroupCall

    // Copied from TDLib's get_message_content_index_mask: a missed call is incoming and missed or declined.
    private fun Message.isMissedCall(): Boolean = !isOutgoing && when (val content = content) {
        is MessageCall -> content.discardReason.let { it is CallDiscardReasonMissed || it is CallDiscardReasonDeclined }
        is MessageGroupCall -> content.wasMissed
        else -> false
    }

    private fun FoundMessages.withContent(update: UpdateMessageContent): FoundMessages {
        val changes: (Message) -> Boolean = { it.chatId == update.chatId && it.id == update.messageId }
        if (messages.none(changes)) return this
        return copy(messages = messages.map { if (changes(it)) it.copy(content = update.newContent) else it })
    }

    private fun <K, V> PersistentMap<K, V>.editing(transform: (K, V) -> V): PersistentMap<K, V> =
        entries.fold(this) { all, entry ->
            val changed = transform(entry.key, entry.value)
            if (changed === entry.value) all else all.putting(entry.key, changed)
        }
}
