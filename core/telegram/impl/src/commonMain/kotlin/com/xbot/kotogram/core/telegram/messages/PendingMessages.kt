package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import io.xbot.tdlib.api.MessageSendingStatePending
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateDeleteMessages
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

// Adapted from TelegramCore's PendingMessageManager.pendingMessageCount; TDLib announces every send, a resumed one too.
internal class PendingMessages : ManagedOperation {
    val pendingMessageCount: StateFlow<Map<Long, Int>>
        field = MutableStateFlow<Map<Long, Int>>(emptyMap())

    private var pending: PersistentMap<Long, PersistentSet<Long>> = persistentMapOf()

    override fun start(instance: TdlibInstance) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            instance.client.updates.collect { update ->
                val next = pending.applying(update)
                if (next !== pending) {
                    pending = next
                    pendingMessageCount.value = next.mapValues { it.value.size }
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
