package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.BotMediaPreview
import io.xbot.tdlib.api.BotMediaPreviewInfo
import io.xbot.tdlib.api.BotSetting
import io.xbot.tdlib.api.CheckChatUsernameResult
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.InputChatPhoto
import io.xbot.tdlib.api.InputStoryContent
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

@Suppress("TooManyFunctions")
interface BotInfoRepository {
    val allowedBotUsernamePremiumSuffixes: StateFlow<List<String>>

    fun ownedBots(): Flow<Loadable<List<Long>>>

    fun botMediaPreviews(botUserId: Long): Flow<Loadable<List<BotMediaPreview>>>

    fun botMediaPreviewInfo(
        botUserId: Long,
        languageCode: String,
    ): Flow<Loadable<BotMediaPreviewInfo>>

    suspend fun createBot(
        managerBotUserId: Long,
        name: String,
        username: String,
        viaLink: Boolean,
    ): Either<TelegramError, User>

    suspend fun checkBotUsername(
        username: String,
        isSecondary: Boolean,
    ): Either<TelegramError, CheckChatUsernameResult>

    suspend fun setBotName(
        botUserId: Long,
        languageCode: String,
        name: String,
    ): Either<TelegramError, Unit>

    suspend fun getBotName(
        botUserId: Long,
        languageCode: String,
    ): Either<TelegramError, String>

    suspend fun setBotProfilePhoto(
        botUserId: Long,
        photo: InputChatPhoto?,
    ): Either<TelegramError, Unit>

    suspend fun addBotSecondaryUsername(
        botUserId: Long,
        username: String,
    ): Either<TelegramError, Unit>

    suspend fun deleteBotSecondaryUsername(botUserId: Long): Either<TelegramError, Unit>

    suspend fun toggleBotUsernameIsActive(
        botUserId: Long,
        username: String,
        isActive: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun reorderBotActiveUsernames(
        botUserId: Long,
        usernames: List<String>,
    ): Either<TelegramError, Unit>

    suspend fun setBotInfoDescription(
        botUserId: Long,
        languageCode: String,
        description: String,
    ): Either<TelegramError, Unit>

    suspend fun getBotInfoDescription(
        botUserId: Long,
        languageCode: String,
    ): Either<TelegramError, String>

    suspend fun setBotInfoShortDescription(
        botUserId: Long,
        languageCode: String,
        shortDescription: String,
    ): Either<TelegramError, Unit>

    suspend fun getBotInfoShortDescription(
        botUserId: Long,
        languageCode: String,
    ): Either<TelegramError, String>

    suspend fun setBotSettings(
        botUserId: Long,
        settings: List<BotSetting>,
    ): Either<TelegramError, Unit>

    suspend fun inviteUsersToBot(
        botUserId: Long,
        userIds: List<Long>,
    ): Either<TelegramError, Unit>

    suspend fun setMessageSenderBotVerification(
        botUserId: Long,
        verifiedId: MessageSender,
        customDescription: FormattedText,
    ): Either<TelegramError, Unit>

    suspend fun removeMessageSenderBotVerification(
        botUserId: Long,
        verifiedId: MessageSender,
    ): Either<TelegramError, Unit>

    suspend fun addBotMediaPreview(
        botUserId: Long,
        languageCode: String,
        content: InputStoryContent,
    ): Either<TelegramError, BotMediaPreview>

    suspend fun editBotMediaPreview(
        botUserId: Long,
        languageCode: String,
        fileId: Int,
        content: InputStoryContent,
    ): Either<TelegramError, BotMediaPreview>

    suspend fun reorderBotMediaPreviews(
        botUserId: Long,
        languageCode: String,
        fileIds: List<Int>,
    ): Either<TelegramError, Unit>

    suspend fun deleteBotMediaPreviews(
        botUserId: Long,
        languageCode: String,
        fileIds: List<Int>,
    ): Either<TelegramError, Unit>
}
