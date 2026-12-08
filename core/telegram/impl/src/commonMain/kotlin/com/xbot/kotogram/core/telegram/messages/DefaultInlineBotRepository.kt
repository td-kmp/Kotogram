package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.cached
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.withRecentInlineBots
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.CallbackQueryAnswer
import io.xbot.tdlib.api.CallbackQueryPayload
import io.xbot.tdlib.api.GetCallbackQueryAnswer
import io.xbot.tdlib.api.GetInlineQueryResults
import io.xbot.tdlib.api.GetRecentInlineBots
import io.xbot.tdlib.api.InlineQueryResults
import io.xbot.tdlib.api.KeyboardButtonSource
import io.xbot.tdlib.api.Location
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.SendBotStartMessage
import io.xbot.tdlib.api.ShareChatWithBot
import io.xbot.tdlib.api.ShareUsersWithBot
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow

// Adapted from TelegramCore's requestChatContextResults, requestMessageActionCallback and RequestStartBot.swift.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultInlineBotRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : InlineBotRepository {
    override fun recentInlineBots(): Flow<Loadable<List<Long>>> = store.cached({
        it.chatSearch.recentInlineBotIds
    }, asksAgain = true) {
        client.request(GetRecentInlineBots).onRight { found ->
            store.update { state -> state.copy(chatSearch = state.chatSearch.withRecentInlineBots(found.userIds)) }
        }
    }

    override suspend fun getInlineQueryResults(
        botUserId: Long,
        chatId: Long,
        userLocation: Location?,
        query: String,
        offset: String,
    ): Either<TelegramError, InlineQueryResults> = client.request(
        GetInlineQueryResults(
            botUserId = botUserId,
            chatId = chatId,
            userLocation = userLocation,
            query = query,
            offset = offset,
        ),
    )

    override suspend fun getCallbackQueryAnswer(
        chatId: Long,
        messageId: Long,
        payload: CallbackQueryPayload,
    ): Either<TelegramError, CallbackQueryAnswer> =
        client.request(GetCallbackQueryAnswer(chatId = chatId, messageId = messageId, payload = payload))

    override suspend fun sendBotStartMessage(
        botUserId: Long,
        chatId: Long,
        parameter: String,
    ): Either<TelegramError, Message> =
        client.request(SendBotStartMessage(botUserId = botUserId, chatId = chatId, parameter = parameter))

    override suspend fun shareUsersWithBot(
        source: KeyboardButtonSource,
        buttonId: Int,
        sharedUserIds: List<Long>,
        onlyCheck: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ShareUsersWithBot(source = source, buttonId = buttonId, sharedUserIds = sharedUserIds, onlyCheck = onlyCheck),
    ).map { }

    override suspend fun shareChatWithBot(
        source: KeyboardButtonSource,
        buttonId: Int,
        sharedChatId: Long,
        onlyCheck: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ShareChatWithBot(source = source, buttonId = buttonId, sharedChatId = sharedChatId, onlyCheck = onlyCheck),
    ).map { }
}
