package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.LoadedList
import com.xbot.kotogram.core.telegram.extensions.editing
import com.xbot.kotogram.core.telegram.extensions.editingList
import com.xbot.kotogram.core.telegram.extensions.inserting
import com.xbot.kotogram.core.telegram.extensions.isCall
import com.xbot.kotogram.core.telegram.extensions.isMissedCall
import com.xbot.kotogram.core.telegram.extensions.reloading
import com.xbot.kotogram.core.telegram.extensions.removingLoaded
import com.xbot.kotogram.core.telegram.extensions.replacing
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateCall
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateMessageContent
import io.xbot.tdlib.api.UpdateNewMessage

internal fun AccountState.reduceCalls(update: Update): AccountState {
    val reduced = calls.reduce(update)
    return if (reduced === calls) this else copy(calls = reduced)
}

private fun CallsState.reduce(update: Update): CallsState = when (update) {
    is UpdateCall -> update.let { copy(calls = calls.putting(it.call.id, it.call)) }

    is UpdateNewMessage -> {
        val message = update.message
        if (!message.isCall()) {
            this
        } else {
            editingCallMessages { onlyMissed, list ->
                if (onlyMissed && !message.isMissedCall()) list else list.inserting(message) { it.isSame(message) }
            }
        }
    }

    is UpdateMessageContent -> {
        editingCallMessages { _, list ->
            list.replacing({
                it.chatId == update.chatId && it.id == update.messageId
            }) { it.copy(content = update.newContent) }
        }
    }

    is UpdateDeleteMessages -> {
        if (!update.isPermanent) {
            this
        } else {
            editingCallMessages { _, list ->
                list.removingLoaded { it.chatId == update.chatId && it.id in update.messageIds }
            }
        }
    }

    else -> this
}

private inline fun CallsState.editingCallMessages(
    edit: (onlyMissed: Boolean, LoadedList<Message>) -> LoadedList<Message>,
): CallsState {
    val edited = callMessages.editing { onlyMissed, slot -> slot.editingList { edit(onlyMissed, this) } }
    return if (edited === callMessages) this else copy(callMessages = edited)
}

private fun Message.isSame(other: Message): Boolean = chatId == other.chatId && id == other.id

internal fun CallsState.reloadingCallMessages(): CallsState =
    if (callMessages.isEmpty()) this else copy(callMessages = callMessages.editing { _, slot -> slot.reloading() })
