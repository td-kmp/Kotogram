package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.uploadProgress
import com.xbot.kotogram.core.telegram.extensions.uploadedFile
import com.xbot.kotogram.core.telegram.messages.PendingUpload
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageSendingStatePending
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateFile
import io.xbot.tdlib.api.UpdateMessageSendFailed
import io.xbot.tdlib.api.UpdateMessageSendSucceeded
import io.xbot.tdlib.api.UpdateNewMessage
import kotlinx.collections.immutable.persistentSetOf

// Adapted from TelegramCore's PendingMessageManager: what is being sent, and how far each upload has got.
internal fun AccountState.reducePendingMessages(action: Any): AccountState {
    val reduced = pendingMessages.reduce(action)
    return if (reduced === pendingMessages) this else copy(pendingMessages = reduced)
}

private fun PendingMessagesState.reduce(action: Any): PendingMessagesState = when (action) {
    is UpdateNewMessage -> action.let { update ->
        val message = update.message
        if (message.sendingState is MessageSendingStatePending) adding(message) else this
    }

    is UpdateMessageSendSucceeded -> action.let { removing(it.message.chatId, [it.oldMessageId]) }

    is UpdateMessageSendFailed -> action.let { removing(it.message.chatId, [it.oldMessageId]) }

    is UpdateDeleteMessages -> action.let { removing(it.chatId, it.messageIds) }

    is UpdateFile -> action.let { update ->
        val progress = update.file.uploadProgress
        val changed = uploads.filter { it.value.fileId == update.file.id && it.value.progress != progress }
        if (changed.isEmpty()) {
            this
        } else {
            copy(
                uploads = changed.entries.fold(uploads) { all, entry ->
                    all.putting(entry.key, entry.value.copy(progress = progress))
                },
            )
        }
    }

    else -> this
}

private fun PendingMessagesState.adding(message: Message): PendingMessagesState {
    val ids = messageIds[message.chatId] ?: persistentSetOf()
    val file = message.content.uploadedFile()
    return copy(
        messageIds = messageIds.putting(message.chatId, ids.adding(message.id)),
        uploads = if (file == null) {
            uploads
        } else {
            uploads.putting(MessageKey(message.chatId, message.id), PendingUpload(file.id, file.uploadProgress))
        },
    )
}

private fun PendingMessagesState.removing(
    chatId: Long,
    removed: List<Long>,
): PendingMessagesState {
    val ids = messageIds[chatId]
    val left = ids?.removingAll(removed)
    val keptUploads = removed.fold(uploads) { all, id -> all.removing(MessageKey(chatId, id)) }
    val keptIds = when {
        ids == null || left == null || left.size == ids.size -> messageIds
        left.isEmpty() -> messageIds.removing(chatId)
        else -> messageIds.putting(chatId, left)
    }
    return if (keptIds === messageIds &&
        keptUploads === uploads
    ) this else copy(messageIds = keptIds, uploads = keptUploads)
}
