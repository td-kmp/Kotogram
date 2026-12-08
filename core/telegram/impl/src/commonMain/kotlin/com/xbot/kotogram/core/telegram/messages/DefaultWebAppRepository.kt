package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import arrow.core.recover
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.offsetContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.stateView
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.bufferedEvents
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.AllowBotToSendMessages
import io.xbot.tdlib.api.AttachmentMenuBot
import io.xbot.tdlib.api.CanBotSendMessages
import io.xbot.tdlib.api.CheckWebAppFileDownload
import io.xbot.tdlib.api.CloseWebApp
import io.xbot.tdlib.api.CustomRequestResult
import io.xbot.tdlib.api.FoundUsers
import io.xbot.tdlib.api.FoundWebApp
import io.xbot.tdlib.api.GetAttachmentMenuBot
import io.xbot.tdlib.api.GetGrossingWebAppBots
import io.xbot.tdlib.api.GetGuardBotWebAppUrl
import io.xbot.tdlib.api.GetMainWebApp
import io.xbot.tdlib.api.GetPreparedInlineMessage
import io.xbot.tdlib.api.GetPreparedKeyboardButton
import io.xbot.tdlib.api.GetThemeParametersJsonString
import io.xbot.tdlib.api.GetWebAppLinkUrl
import io.xbot.tdlib.api.GetWebAppPlaceholder
import io.xbot.tdlib.api.GetWebAppUrl
import io.xbot.tdlib.api.InputMessageReplyTo
import io.xbot.tdlib.api.KeyboardButton
import io.xbot.tdlib.api.MainWebApp
import io.xbot.tdlib.api.MessageTopic
import io.xbot.tdlib.api.OpenWebApp
import io.xbot.tdlib.api.Outline
import io.xbot.tdlib.api.PreparedInlineMessage
import io.xbot.tdlib.api.SearchWebApp
import io.xbot.tdlib.api.SendWebAppCustomRequest
import io.xbot.tdlib.api.SendWebAppData
import io.xbot.tdlib.api.ThemeParameters
import io.xbot.tdlib.api.ToggleBotCanManageEmojiStatus
import io.xbot.tdlib.api.ToggleBotIsAddedToAttachmentMenu
import io.xbot.tdlib.api.UpdateWebAppMessageSent
import io.xbot.tdlib.api.WebAppInfo
import io.xbot.tdlib.api.WebAppOpenParameters
import io.xbot.tdlib.api.WebAppUrl
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's BotWebView.swift and AttachMenuBots.swift, over TDLib's Web Apps.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class, binding = binding<WebAppRepository>())
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
internal class DefaultWebAppRepository(
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : WebAppRepository,
    ManagedOperation {
    private val events = bufferedEvents<UpdateWebAppMessageSent, Long> { it.webAppLaunchId }

    override val attachmentMenuBots: StateFlow<List<AttachmentMenuBot>> =
        store.stateView(scope) { it.webApps.attachmentMenuBots }

    override val trustedMiniAppBotIds: StateFlow<List<Long>> =
        store.stateView(scope) { it.webApps.trustedMiniAppBotIds }

    override val webAppMessagesSent: Flow<Long> = events.events

    override fun grossingWebAppBotsContext(): PagedContext<Long, FoundUsers> = store.offsetContext(
        key = Unit,
        slots = { it.webApps.grossingBots },
        setSlots = { copy(webApps = webApps.copy(grossingBots = it)) },
        load = { client.request(GetGrossingWebAppBots(offset = it, limit = PAGE)) },
        items = FoundUsers::userIds,
        nextOffset = FoundUsers::nextOffset,
        identity = { it },
    )

    override suspend fun getWebAppUrl(
        botUserId: Long,
        url: String,
        parameters: WebAppOpenParameters,
    ): Either<TelegramError, WebAppUrl> =
        client.request(GetWebAppUrl(botUserId = botUserId, url = url, parameters = parameters))

    override suspend fun openWebApp(
        chatId: Long,
        botUserId: Long,
        url: String,
        topicId: MessageTopic?,
        replyTo: InputMessageReplyTo?,
        parameters: WebAppOpenParameters,
    ): Either<TelegramError, WebAppInfo> = client.request(
        OpenWebApp(
            chatId = chatId,
            botUserId = botUserId,
            url = url,
            topicId = topicId,
            replyTo = replyTo,
            parameters = parameters,
        ),
    )

    override suspend fun closeWebApp(webAppLaunchId: Long): Either<TelegramError, Unit> =
        client.request(CloseWebApp(webAppLaunchId = webAppLaunchId)).map { }

    override suspend fun getWebAppLinkUrl(
        chatId: Long,
        botUserId: Long,
        webAppShortName: String,
        startParameter: String,
        allowWriteAccess: Boolean,
        parameters: WebAppOpenParameters,
    ): Either<TelegramError, WebAppUrl> = client.request(
        GetWebAppLinkUrl(
            chatId = chatId,
            botUserId = botUserId,
            webAppShortName = webAppShortName,
            startParameter = startParameter,
            allowWriteAccess = allowWriteAccess,
            parameters = parameters,
        ),
    )

    override suspend fun getMainWebApp(
        chatId: Long,
        botUserId: Long,
        startParameter: String,
        parameters: WebAppOpenParameters,
    ): Either<TelegramError, MainWebApp> = client.request(
        GetMainWebApp(chatId = chatId, botUserId = botUserId, startParameter = startParameter, parameters = parameters),
    )

    override suspend fun getGuardBotWebAppUrl(
        queryId: Long,
        parameters: WebAppOpenParameters,
    ): Either<TelegramError, WebAppUrl> =
        client.request(GetGuardBotWebAppUrl(queryId = queryId, parameters = parameters))

    override suspend fun searchWebApp(
        botUserId: Long,
        webAppShortName: String,
    ): Either<TelegramError, FoundWebApp> =
        client.request(SearchWebApp(botUserId = botUserId, webAppShortName = webAppShortName))

    override suspend fun getWebAppPlaceholder(botUserId: Long): Either<TelegramError, Outline> =
        client.request(GetWebAppPlaceholder(botUserId = botUserId))

    override suspend fun sendWebAppData(
        botUserId: Long,
        buttonText: String,
        data: String,
    ): Either<TelegramError, Unit> =
        client.request(SendWebAppData(botUserId = botUserId, buttonText = buttonText, data = data)).map { }

    override suspend fun sendWebAppCustomRequest(
        botUserId: Long,
        method: String,
        parameters: String,
    ): Either<TelegramError, CustomRequestResult> =
        client.request(SendWebAppCustomRequest(botUserId = botUserId, method = method, parameters = parameters))

    override suspend fun checkWebAppFileDownload(
        botUserId: Long,
        fileName: String,
        url: String,
    ): Either<TelegramError, Unit> =
        client.request(CheckWebAppFileDownload(botUserId = botUserId, fileName = fileName, url = url)).map { }

    override suspend fun getThemeParametersJsonString(theme: ThemeParameters): Either<TelegramError, String> =
        client.request(GetThemeParametersJsonString(theme = theme)).map { it.text }

    override suspend fun getPreparedInlineMessage(
        botUserId: Long,
        preparedMessageId: String,
    ): Either<TelegramError, PreparedInlineMessage> =
        client.request(GetPreparedInlineMessage(botUserId = botUserId, preparedMessageId = preparedMessageId))

    override suspend fun getPreparedKeyboardButton(
        botUserId: Long,
        preparedButtonId: String,
    ): Either<TelegramError, KeyboardButton> =
        client.request(GetPreparedKeyboardButton(botUserId = botUserId, preparedButtonId = preparedButtonId))

    override suspend fun toggleBotCanManageEmojiStatus(
        botUserId: Long,
        canManageEmojiStatus: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleBotCanManageEmojiStatus(botUserId = botUserId, canManageEmojiStatus = canManageEmojiStatus),
    ).map { }

    override suspend fun canBotSendMessages(botUserId: Long): Either<TelegramError, Boolean> =
        client.request(CanBotSendMessages(botUserId = botUserId)).map { true }
            .recover { error -> if (error is TelegramError.NotFound) false else raise(error) }

    override suspend fun allowBotToSendMessages(botUserId: Long): Either<TelegramError, Unit> =
        client.request(AllowBotToSendMessages(botUserId = botUserId)).map { }

    override suspend fun getAttachmentMenuBot(botUserId: Long): Either<TelegramError, AttachmentMenuBot> =
        client.request(GetAttachmentMenuBot(botUserId = botUserId))

    override suspend fun toggleBotIsAddedToAttachmentMenu(
        botUserId: Long,
        isAdded: Boolean,
        allowWriteAccess: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleBotIsAddedToAttachmentMenu(botUserId = botUserId, isAdded = isAdded, allowWriteAccess = allowWriteAccess),
    ).map { }

    override fun start() = events.follow(store, scope)

    private companion object {
        const val PAGE = 50
    }
}
