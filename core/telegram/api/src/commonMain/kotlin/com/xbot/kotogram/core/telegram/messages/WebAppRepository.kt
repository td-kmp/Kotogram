package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.AttachmentMenuBot
import io.xbot.tdlib.api.CustomRequestResult
import io.xbot.tdlib.api.FoundUsers
import io.xbot.tdlib.api.FoundWebApp
import io.xbot.tdlib.api.InputMessageReplyTo
import io.xbot.tdlib.api.KeyboardButton
import io.xbot.tdlib.api.MainWebApp
import io.xbot.tdlib.api.MessageTopic
import io.xbot.tdlib.api.Outline
import io.xbot.tdlib.api.PreparedInlineMessage
import io.xbot.tdlib.api.ThemeParameters
import io.xbot.tdlib.api.WebAppInfo
import io.xbot.tdlib.api.WebAppOpenParameters
import io.xbot.tdlib.api.WebAppUrl
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

@Suppress("TooManyFunctions")
interface WebAppRepository {
    val attachmentMenuBots: StateFlow<List<AttachmentMenuBot>>

    val trustedMiniAppBotIds: StateFlow<List<Long>>

    val webAppMessagesSent: Flow<Set<Long>>

    fun acknowledgeWebAppMessageSent(webAppLaunchId: Long)

    fun grossingWebAppBotsContext(): PagedContext<Long, FoundUsers>

    suspend fun getWebAppUrl(
        botUserId: Long,
        url: String,
        parameters: WebAppOpenParameters,
    ): Either<TelegramError, WebAppUrl>

    @Suppress("LongParameterList")
    suspend fun openWebApp(
        chatId: Long,
        botUserId: Long,
        url: String,
        topicId: MessageTopic?,
        replyTo: InputMessageReplyTo?,
        parameters: WebAppOpenParameters,
    ): Either<TelegramError, WebAppInfo>

    suspend fun closeWebApp(webAppLaunchId: Long): Either<TelegramError, Unit>

    @Suppress("LongParameterList")
    suspend fun getWebAppLinkUrl(
        chatId: Long,
        botUserId: Long,
        webAppShortName: String,
        startParameter: String,
        allowWriteAccess: Boolean,
        parameters: WebAppOpenParameters,
    ): Either<TelegramError, WebAppUrl>

    suspend fun getMainWebApp(
        chatId: Long,
        botUserId: Long,
        startParameter: String,
        parameters: WebAppOpenParameters,
    ): Either<TelegramError, MainWebApp>

    suspend fun getGuardBotWebAppUrl(
        queryId: Long,
        parameters: WebAppOpenParameters,
    ): Either<TelegramError, WebAppUrl>

    suspend fun searchWebApp(
        botUserId: Long,
        webAppShortName: String,
    ): Either<TelegramError, FoundWebApp>

    suspend fun getWebAppPlaceholder(botUserId: Long): Either<TelegramError, Outline>

    suspend fun sendWebAppData(
        botUserId: Long,
        buttonText: String,
        data: String,
    ): Either<TelegramError, Unit>

    suspend fun sendWebAppCustomRequest(
        botUserId: Long,
        method: String,
        parameters: String,
    ): Either<TelegramError, CustomRequestResult>

    suspend fun checkWebAppFileDownload(
        botUserId: Long,
        fileName: String,
        url: String,
    ): Either<TelegramError, Unit>

    suspend fun getThemeParametersJsonString(theme: ThemeParameters): Either<TelegramError, String>

    suspend fun getPreparedInlineMessage(
        botUserId: Long,
        preparedMessageId: String,
    ): Either<TelegramError, PreparedInlineMessage>

    suspend fun getPreparedKeyboardButton(
        botUserId: Long,
        preparedButtonId: String,
    ): Either<TelegramError, KeyboardButton>

    suspend fun toggleBotCanManageEmojiStatus(
        botUserId: Long,
        canManageEmojiStatus: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun canBotSendMessages(botUserId: Long): Either<TelegramError, Boolean>

    suspend fun allowBotToSendMessages(botUserId: Long): Either<TelegramError, Unit>

    suspend fun getAttachmentMenuBot(botUserId: Long): Either<TelegramError, AttachmentMenuBot>

    suspend fun toggleBotIsAddedToAttachmentMenu(
        botUserId: Long,
        isAdded: Boolean,
        allowWriteAccess: Boolean,
    ): Either<TelegramError, Unit>
}
