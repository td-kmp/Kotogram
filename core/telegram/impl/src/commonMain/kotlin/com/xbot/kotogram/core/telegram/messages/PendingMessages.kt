package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.uploadProgress
import com.xbot.kotogram.core.telegram.extensions.uploadedFile
import com.xbot.kotogram.core.telegram.store.MessageKey
import io.xbot.tdlib.api.MessageSendingStatePending
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateFile
import io.xbot.tdlib.api.UpdateMessageSendFailed
import io.xbot.tdlib.api.UpdateMessageSendSucceeded
import io.xbot.tdlib.api.UpdateNewMessage
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Adapted from TelegramCore's PendingMessageManager: pendingMessageCount and pendingMediaUploads, from TDLib's updates.
internal class PendingMessages : ManagedOperation {
    val pendingMessageCount: StateFlow<Map<Long, Int>>
        field = MutableStateFlow<Map<Long, Int>>(emptyMap())

    val pendingMediaUploads: StateFlow<Map<MessageKey, Float>>
        field = MutableStateFlow<Map<MessageKey, Float>>(emptyMap())

    private var pending: PersistentMap<Long, PersistentSet<Long>> = persistentMapOf()
    private var uploads: PersistentMap<MessageKey, PendingUpload> = persistentMapOf()

    override fun start(instance: TdlibInstance) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            instance.client.updates.collect { update ->
                val next = pending.applying(update)
                if (next !== pending) {
                    pending = next
                    pendingMessageCount.value = next.mapValues { it.value.size }
                }
                val nextUploads = uploads.applyingUploads(update)
                if (nextUploads !== uploads) {
                    uploads = nextUploads
                    pendingMediaUploads.value = nextUploads.mapValues { it.value.progress }
                }
            }
        }
    }

    private fun PersistentMap<Long, PersistentSet<Long>>.applying(update: Update) = when (update) {
        is UpdateNewMessage -> if (update.message.sendingState is MessageSendingStatePending) {
            adding(update.message.chatId, update.message.id)
        } else {
            this
        }

        is UpdateMessageSendSucceeded -> removing(update.message.chatId, [update.oldMessageId])

        is UpdateMessageSendFailed -> removing(update.message.chatId, [update.oldMessageId])

        is UpdateDeleteMessages -> removing(update.chatId, update.messageIds)

        else -> this
    }

    private fun PersistentMap<MessageKey, PendingUpload>.applyingUploads(update: Update) = when (update) {
        is UpdateNewMessage -> {
            val file = update.message.content.uploadedFile()
            if (update.message.sendingState is MessageSendingStatePending && file != null) {
                putting(
                    MessageKey(update.message.chatId, update.message.id),
                    PendingUpload(file.id, file.uploadProgress),
                )
            } else {
                this
            }
        }

        is UpdateFile -> entries.fold(this) { uploads, entry ->
            val progress = update.file.uploadProgress
            if (entry.value.fileId == update.file.id && entry.value.progress != progress) {
                uploads.putting(entry.key, entry.value.copy(progress = progress))
            } else {
                uploads
            }
        }

        is UpdateMessageSendSucceeded -> removing(MessageKey(update.message.chatId, update.oldMessageId))

        is UpdateMessageSendFailed -> removing(MessageKey(update.message.chatId, update.oldMessageId))

        is UpdateDeleteMessages -> update.messageIds.fold(this) { uploads, id ->
            uploads.removing(MessageKey(update.chatId, id))
        }

        else -> this
    }

    private fun PersistentMap<Long, PersistentSet<Long>>.adding(
        chatId: Long,
        messageId: Long,
    ) = putting(chatId, (this[chatId] ?: persistentSetOf()).adding(messageId))

    private fun PersistentMap<Long, PersistentSet<Long>>.removing(
        chatId: Long,
        messageIds: List<Long>,
    ): PersistentMap<Long, PersistentSet<Long>> {
        val ids = this[chatId] ?: return this
        val left = ids.removingAll(messageIds)
        return when {
            left.size == ids.size -> this
            left.isEmpty() -> removing(chatId)
            else -> putting(chatId, left)
        }
    }
}
