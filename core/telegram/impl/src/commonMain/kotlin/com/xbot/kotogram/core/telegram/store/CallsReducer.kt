package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.LoadedList
import com.xbot.kotogram.core.telegram.extensions.editing
import com.xbot.kotogram.core.telegram.extensions.editingList
import com.xbot.kotogram.core.telegram.extensions.inserting
import com.xbot.kotogram.core.telegram.extensions.isCall
import com.xbot.kotogram.core.telegram.extensions.isMissedCall
import com.xbot.kotogram.core.telegram.extensions.removingLoaded
import com.xbot.kotogram.core.telegram.extensions.replacing
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.UpdateCall
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateMessageContent
import io.xbot.tdlib.api.UpdateNewMessage

internal fun AccountState.reduceCalls(action: Any): AccountState {
    val reduced = calls.reduce(action)
    return if (reduced === calls) this else copy(calls = reduced)
}

private fun CallsState.reduce(action: Any): CallsState = when (action) {
    is UpdateCall -> action.let { copy(calls = calls.putting(it.call.id, it.call)) }

    is UpdateNewMessage -> action.let { update ->
        val message = update.message
        if (!message.isCall()) {
            this
        } else {
            editingCallMessages { onlyMissed, list ->
                if (onlyMissed && !message.isMissedCall()) list else list.inserting(message) { it.isSame(message) }
            }
        }
    }

    is UpdateMessageContent -> action.let { update ->
        editingCallMessages { _, list ->
            list.replacing({
                it.chatId == update.chatId && it.id == update.messageId
            }) { it.copy(content = update.newContent) }
        }
    }

    is UpdateDeleteMessages -> action.let { update ->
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
