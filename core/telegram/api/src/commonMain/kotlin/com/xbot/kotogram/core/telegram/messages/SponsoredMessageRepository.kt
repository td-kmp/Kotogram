package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.ReportSponsoredResult
import io.xbot.tdlib.api.SponsoredChats
import io.xbot.tdlib.api.SponsoredMessages
import io.xbot.tdlib.api.VideoMessageAdvertisements
import kotlinx.coroutines.flow.Flow

interface SponsoredMessageRepository {
    fun chatSponsoredMessages(chatId: Long): Flow<SponsoredMessages?>

    suspend fun clickChatSponsoredMessage(
        chatId: Long,
        messageId: Long,
        isMediaClick: Boolean,
        fromFullscreen: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun reportChatSponsoredMessage(
        chatId: Long,
        messageId: Long,
        optionId: ByteArray,
    ): Either<TelegramError, ReportSponsoredResult>

    suspend fun getSearchSponsoredChats(query: String): Either<TelegramError, SponsoredChats>

    suspend fun viewSponsoredChat(sponsoredChatUniqueId: Long): Either<TelegramError, Unit>

    suspend fun openSponsoredChat(sponsoredChatUniqueId: Long): Either<TelegramError, Unit>

    suspend fun reportSponsoredChat(
        sponsoredChatUniqueId: Long,
        optionId: ByteArray,
    ): Either<TelegramError, ReportSponsoredResult>

    suspend fun getVideoMessageAdvertisements(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, VideoMessageAdvertisements>

    suspend fun viewVideoMessageAdvertisement(advertisementUniqueId: Long): Either<TelegramError, Unit>

    suspend fun clickVideoMessageAdvertisement(advertisementUniqueId: Long): Either<TelegramError, Unit>

    suspend fun reportVideoMessageAdvertisement(
        advertisementUniqueId: Long,
        optionId: ByteArray,
    ): Either<TelegramError, ReportSponsoredResult>
}
