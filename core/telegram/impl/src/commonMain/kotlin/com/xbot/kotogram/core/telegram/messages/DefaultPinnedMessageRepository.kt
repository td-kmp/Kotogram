package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.GetChatPinnedMessage
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.PinChatMessage
import io.xbot.tdlib.api.UnpinAllChatMessages
import io.xbot.tdlib.api.UnpinChatMessage
import io.xbot.tdlib.client.TdClient

// Adapted from TelegramCore's requestUpdatePinnedMessage and requestUnpinAllMessages.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultPinnedMessageRepository(
    private val client: TdClient,
) : PinnedMessageRepository {
    override suspend fun pinChatMessage(
        chatId: Long,
        messageId: Long,
        disableNotification: Boolean,
        onlyForSelf: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        PinChatMessage(
            chatId = chatId,
            messageId = messageId,
            disableNotification = disableNotification,
            onlyForSelf = onlyForSelf,
        ),
    ).map { }

    override suspend fun unpinChatMessage(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, Unit> = client.request(UnpinChatMessage(chatId = chatId, messageId = messageId)).map { }

    override suspend fun unpinAllChatMessages(chatId: Long): Either<TelegramError, Unit> =
        client.request(UnpinAllChatMessages(chatId = chatId)).map { }

    override suspend fun getChatPinnedMessage(chatId: Long): Either<TelegramError, Message> =
        client.request(GetChatPinnedMessage(chatId = chatId))
}
