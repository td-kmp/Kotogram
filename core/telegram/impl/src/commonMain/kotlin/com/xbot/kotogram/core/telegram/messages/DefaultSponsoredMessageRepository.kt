package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.ClickChatSponsoredMessage
import io.xbot.tdlib.api.ClickVideoMessageAdvertisement
import io.xbot.tdlib.api.GetChatSponsoredMessages
import io.xbot.tdlib.api.GetSearchSponsoredChats
import io.xbot.tdlib.api.GetVideoMessageAdvertisements
import io.xbot.tdlib.api.OpenSponsoredChat
import io.xbot.tdlib.api.ReportChatSponsoredMessage
import io.xbot.tdlib.api.ReportSponsoredChat
import io.xbot.tdlib.api.ReportSponsoredResult
import io.xbot.tdlib.api.ReportSponsoredResultAdsHidden
import io.xbot.tdlib.api.ReportSponsoredResultOk
import io.xbot.tdlib.api.ReportVideoMessageAdvertisement
import io.xbot.tdlib.api.SponsoredChats
import io.xbot.tdlib.api.SponsoredMessages
import io.xbot.tdlib.api.VideoMessageAdvertisements
import io.xbot.tdlib.api.ViewSponsoredChat
import io.xbot.tdlib.api.ViewVideoMessageAdvertisement
import io.xbot.tdlib.client.TdClient
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Adapted from TelegramCore's AdMessagesHistoryContext and AdPeers, over TDLib's sponsored messages.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultSponsoredMessageRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : SponsoredMessageRepository {
    override fun chatSponsoredMessages(chatId: Long): Flow<SponsoredMessages?> = channelFlow {
        launch {
            client.request(GetChatSponsoredMessages(chatId = chatId)).onRight { found ->
                store.update { it.copy(sponsoredMessages = it.sponsoredMessages.putting(chatId, found)) }
            }
        }
        store.view { it.sponsoredMessages[chatId] }
            .collect { send(it) }
    }

    override suspend fun clickChatSponsoredMessage(
        chatId: Long,
        messageId: Long,
        isMediaClick: Boolean,
        fromFullscreen: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ClickChatSponsoredMessage(
            chatId = chatId,
            messageId = messageId,
            isMediaClick = isMediaClick,
            fromFullscreen = fromFullscreen,
        ),
    ).map { }

    override suspend fun reportChatSponsoredMessage(
        chatId: Long,
        messageId: Long,
        optionId: ByteArray,
    ): Either<TelegramError, ReportSponsoredResult> =
        client.request(ReportChatSponsoredMessage(chatId = chatId, messageId = messageId, optionId = optionId))
            .onRight { result ->
                when (result) {
                    ReportSponsoredResultOk -> store.update {
                        it.copy(sponsoredMessages = it.sponsoredMessages.without(chatId, messageId))
                    }

                    ReportSponsoredResultAdsHidden -> store.update { it.copy(sponsoredMessages = persistentMapOf()) }

                    else -> Unit
                }
            }

    override suspend fun getSearchSponsoredChats(query: String): Either<TelegramError, SponsoredChats> =
        client.request(GetSearchSponsoredChats(query = query))

    override suspend fun viewSponsoredChat(sponsoredChatUniqueId: Long): Either<TelegramError, Unit> =
        client.request(ViewSponsoredChat(sponsoredChatUniqueId = sponsoredChatUniqueId)).map { }

    override suspend fun openSponsoredChat(sponsoredChatUniqueId: Long): Either<TelegramError, Unit> =
        client.request(OpenSponsoredChat(sponsoredChatUniqueId = sponsoredChatUniqueId)).map { }

    override suspend fun reportSponsoredChat(
        sponsoredChatUniqueId: Long,
        optionId: ByteArray,
    ): Either<TelegramError, ReportSponsoredResult> =
        client.request(ReportSponsoredChat(sponsoredChatUniqueId = sponsoredChatUniqueId, optionId = optionId))

    override suspend fun getVideoMessageAdvertisements(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, VideoMessageAdvertisements> =
        client.request(GetVideoMessageAdvertisements(chatId = chatId, messageId = messageId))

    override suspend fun viewVideoMessageAdvertisement(advertisementUniqueId: Long): Either<TelegramError, Unit> =
        client.request(ViewVideoMessageAdvertisement(advertisementUniqueId = advertisementUniqueId)).map { }

    override suspend fun clickVideoMessageAdvertisement(advertisementUniqueId: Long): Either<TelegramError, Unit> =
        client.request(ClickVideoMessageAdvertisement(advertisementUniqueId = advertisementUniqueId)).map { }

    override suspend fun reportVideoMessageAdvertisement(
        advertisementUniqueId: Long,
        optionId: ByteArray,
    ): Either<TelegramError, ReportSponsoredResult> = client.request(
        ReportVideoMessageAdvertisement(advertisementUniqueId = advertisementUniqueId, optionId = optionId),
    )

    private fun PersistentMap<Long, SponsoredMessages>.without(
        chatId: Long,
        messageId: Long,
    ): PersistentMap<Long, SponsoredMessages> {
        val found = this[chatId] ?: return this
        return putting(chatId, found.copy(messages = found.messages.filter { it.messageId != messageId }))
    }
}
