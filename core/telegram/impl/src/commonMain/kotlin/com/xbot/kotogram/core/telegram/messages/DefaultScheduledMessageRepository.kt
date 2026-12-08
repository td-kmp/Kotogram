package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.applying
import com.xbot.kotogram.core.telegram.extensions.changedMessageKey
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.EditMessageSchedulingState
import io.xbot.tdlib.api.GetChatScheduledMessages
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageSchedulingState
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateMessageSendFailed
import io.xbot.tdlib.api.UpdateMessageSendSucceeded
import io.xbot.tdlib.api.UpdateNewMessage
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

// Adapted from TelegramCore's scheduledMessagesViewForLocation: TDLib's list once, then kept current from its updates.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultScheduledMessageRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : ScheduledMessageRepository {
    override fun scheduledMessages(chatId: Long): Flow<List<Message>> = channelFlow {
        val updates = Channel<Update>(Channel.UNLIMITED)
        launch(start = CoroutineStart.UNDISPATCHED) { store.actionsOf<Update>().collect { updates.send(it) } }
        var messages = client.request(GetChatScheduledMessages(chatId = chatId))
            .onLeft { Logger.e { "Scheduled messages of chat $chatId weren't loaded: $it" } }
            .getOrNull()?.messages.orEmpty()
        send(messages)
        for (update in updates) {
            val applied = messages.applying(chatId, update)
            if (applied != messages) {
                messages = applied
                send(messages)
            }
        }
    }

    override suspend fun editMessageSchedulingState(
        chatId: Long,
        messageId: Long,
        schedulingState: MessageSchedulingState?,
    ): Either<TelegramError, Unit> = client.request(
        EditMessageSchedulingState(chatId = chatId, messageId = messageId, schedulingState = schedulingState),
    ).map { }
}

private fun List<Message>.applying(
    chatId: Long,
    update: Update,
): List<Message> = when (update) {
    is UpdateNewMessage -> replacing(update.message.id, update.message, chatId)

    is UpdateMessageSendSucceeded -> replacing(update.oldMessageId, update.message, chatId)

    is UpdateMessageSendFailed -> replacing(update.oldMessageId, update.message, chatId)

    is UpdateDeleteMessages -> if (update.chatId == chatId) filter { it.id !in update.messageIds } else this

    else -> {
        val key = update.changedMessageKey()
        if (key?.chatId == chatId && any { it.id == key.messageId }) map { it.applying(update) } else this
    }
}

private fun List<Message>.replacing(
    oldMessageId: Long,
    message: Message,
    chatId: Long,
): List<Message> = when {
    message.chatId != chatId -> this
    message.schedulingState == null -> filter { it.id != oldMessageId }
    else -> (filter { it.id != oldMessageId && it.id != message.id } + message).sortedByDescending { it.id }
}
