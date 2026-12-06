package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.hasFile
import com.xbot.kotogram.core.telegram.extensions.refreshedView
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.BotMediaPreviewsKey
import com.xbot.kotogram.core.telegram.store.BotsState
import io.xbot.tdlib.api.AddBotMediaPreview
import io.xbot.tdlib.api.AddBotSecondaryUsername
import io.xbot.tdlib.api.BotMediaPreview
import io.xbot.tdlib.api.BotMediaPreviewInfo
import io.xbot.tdlib.api.BotSetting
import io.xbot.tdlib.api.CheckBotUsername
import io.xbot.tdlib.api.CheckChatUsernameResult
import io.xbot.tdlib.api.CreateBot
import io.xbot.tdlib.api.DeleteBotMediaPreviews
import io.xbot.tdlib.api.DeleteBotSecondaryUsername
import io.xbot.tdlib.api.EditBotMediaPreview
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GetBotInfoDescription
import io.xbot.tdlib.api.GetBotInfoShortDescription
import io.xbot.tdlib.api.GetBotMediaPreviewInfo
import io.xbot.tdlib.api.GetBotMediaPreviews
import io.xbot.tdlib.api.GetBotName
import io.xbot.tdlib.api.GetOwnedBots
import io.xbot.tdlib.api.InputChatPhoto
import io.xbot.tdlib.api.InputStoryContent
import io.xbot.tdlib.api.InviteUsersToBot
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.RemoveMessageSenderBotVerification
import io.xbot.tdlib.api.ReorderBotActiveUsernames
import io.xbot.tdlib.api.ReorderBotMediaPreviews
import io.xbot.tdlib.api.SetBotInfoDescription
import io.xbot.tdlib.api.SetBotInfoShortDescription
import io.xbot.tdlib.api.SetBotName
import io.xbot.tdlib.api.SetBotProfilePhoto
import io.xbot.tdlib.api.SetBotSettings
import io.xbot.tdlib.api.SetMessageSenderBotVerification
import io.xbot.tdlib.api.ToggleBotUsernameIsActive
import io.xbot.tdlib.api.User
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's UpdateBotInfo.swift, BotUsernames.swift and BotPreviewStoryListContext.
@Suppress("TooManyFunctions")
internal class DefaultBotInfoRepository(
    private val store: AccountStore,
    instance: TdlibInstance,
    private val client: TdClient,
) : BotInfoRepository {
    override val allowedBotUsernamePremiumSuffixes: StateFlow<List<String>> = store.state
        .map { it.bots.allowedUsernamePremiumSuffixes }
        .distinctUntilChanged { old, new -> old === new }
        .stateIn(instance.scope, SharingStarted.Eagerly, store.state.value.bots.allowedUsernamePremiumSuffixes)

    override fun ownedBots(): Flow<List<Long>?> = store.refreshedView({ it.bots.ownedBotIds }) { loadOwnedBots() }

    override fun botMediaPreviews(botUserId: Long): Flow<List<BotMediaPreview>?> =
        store.refreshedView({ it.bots.mediaPreviews[botUserId] }) { loadMediaPreviews(botUserId) }

    override fun botMediaPreviewInfo(
        botUserId: Long,
        languageCode: String,
    ): Flow<BotMediaPreviewInfo?> {
        val key = BotMediaPreviewsKey(botUserId, languageCode)
        return store.refreshedView({ it.bots.mediaPreviewInfos[key] }) { loadMediaPreviewInfo(key) }
    }

    override suspend fun createBot(
        managerBotUserId: Long,
        name: String,
        username: String,
        viaLink: Boolean,
    ): Either<TelegramError, User> = client.request(
        CreateBot(managerBotUserId = managerBotUserId, name = name, username = username, viaLink = viaLink),
    ).onRight { if (store.state.value.bots.ownedBotIds != null) loadOwnedBots() }

    override suspend fun checkBotUsername(
        username: String,
        isSecondary: Boolean,
    ): Either<TelegramError, CheckChatUsernameResult> =
        client.request(CheckBotUsername(username = username, isSecondary = isSecondary))

    override suspend fun setBotName(
        botUserId: Long,
        languageCode: String,
        name: String,
    ): Either<TelegramError, Unit> =
        client.request(SetBotName(botUserId = botUserId, languageCode = languageCode, name = name)).map { }

    override suspend fun getBotName(
        botUserId: Long,
        languageCode: String,
    ): Either<TelegramError, String> =
        client.request(GetBotName(botUserId = botUserId, languageCode = languageCode)).map { it.text }

    override suspend fun setBotProfilePhoto(
        botUserId: Long,
        photo: InputChatPhoto?,
    ): Either<TelegramError, Unit> = client.request(SetBotProfilePhoto(botUserId = botUserId, photo = photo)).map { }

    override suspend fun addBotSecondaryUsername(
        botUserId: Long,
        username: String,
    ): Either<TelegramError, Unit> =
        client.request(AddBotSecondaryUsername(botUserId = botUserId, username = username)).map { }

    override suspend fun deleteBotSecondaryUsername(botUserId: Long): Either<TelegramError, Unit> =
        client.request(DeleteBotSecondaryUsername(botUserId = botUserId)).map { }

    override suspend fun toggleBotUsernameIsActive(
        botUserId: Long,
        username: String,
        isActive: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleBotUsernameIsActive(botUserId = botUserId, username = username, isActive = isActive),
    ).map { }

    override suspend fun reorderBotActiveUsernames(
        botUserId: Long,
        usernames: List<String>,
    ): Either<TelegramError, Unit> =
        client.request(ReorderBotActiveUsernames(botUserId = botUserId, usernames = usernames)).map { }

    override suspend fun setBotInfoDescription(
        botUserId: Long,
        languageCode: String,
        description: String,
    ): Either<TelegramError, Unit> = client.request(
        SetBotInfoDescription(botUserId = botUserId, languageCode = languageCode, description = description),
    ).map { }

    override suspend fun getBotInfoDescription(
        botUserId: Long,
        languageCode: String,
    ): Either<TelegramError, String> =
        client.request(GetBotInfoDescription(botUserId = botUserId, languageCode = languageCode)).map { it.text }

    override suspend fun setBotInfoShortDescription(
        botUserId: Long,
        languageCode: String,
        shortDescription: String,
    ): Either<TelegramError, Unit> = client.request(
        SetBotInfoShortDescription(
            botUserId = botUserId,
            languageCode = languageCode,
            shortDescription = shortDescription,
        ),
    ).map { }

    override suspend fun getBotInfoShortDescription(
        botUserId: Long,
        languageCode: String,
    ): Either<TelegramError, String> =
        client.request(GetBotInfoShortDescription(botUserId = botUserId, languageCode = languageCode)).map { it.text }

    override suspend fun setBotSettings(
        botUserId: Long,
        settings: List<BotSetting>,
    ): Either<TelegramError, Unit> = client.request(SetBotSettings(botUserId = botUserId, settings = settings)).map { }

    override suspend fun inviteUsersToBot(
        botUserId: Long,
        userIds: List<Long>,
    ): Either<TelegramError, Unit> = client.request(InviteUsersToBot(botUserId = botUserId, userIds = userIds)).map { }

    override suspend fun setMessageSenderBotVerification(
        botUserId: Long,
        verifiedId: MessageSender,
        customDescription: FormattedText,
    ): Either<TelegramError, Unit> = client.request(
        SetMessageSenderBotVerification(
            botUserId = botUserId,
            verifiedId = verifiedId,
            customDescription = customDescription,
        ),
    ).map { }

    override suspend fun removeMessageSenderBotVerification(
        botUserId: Long,
        verifiedId: MessageSender,
    ): Either<TelegramError, Unit> =
        client.request(RemoveMessageSenderBotVerification(botUserId = botUserId, verifiedId = verifiedId)).map { }

    override suspend fun addBotMediaPreview(
        botUserId: Long,
        languageCode: String,
        content: InputStoryContent,
    ): Either<TelegramError, BotMediaPreview> = client.request(
        AddBotMediaPreview(botUserId = botUserId, languageCode = languageCode, content = content),
    ).onRight { added -> editPreviews(botUserId, languageCode) { [added] + it } }

    override suspend fun editBotMediaPreview(
        botUserId: Long,
        languageCode: String,
        fileId: Int,
        content: InputStoryContent,
    ): Either<TelegramError, BotMediaPreview> = client.request(
        EditBotMediaPreview(botUserId = botUserId, languageCode = languageCode, fileId = fileId, content = content),
    ).onRight { edited ->
        editPreviews(botUserId, languageCode) { previews -> previews.map { if (it.hasFile(fileId)) edited else it } }
    }

    override suspend fun reorderBotMediaPreviews(
        botUserId: Long,
        languageCode: String,
        fileIds: List<Int>,
    ): Either<TelegramError, Unit> = client.request(
        ReorderBotMediaPreviews(botUserId = botUserId, languageCode = languageCode, fileIds = fileIds),
    ).map {
        editPreviews(botUserId, languageCode) { previews ->
            previews.sortedBy { preview -> fileIds.indexOfFirst(preview::hasFile).takeIf { it >= 0 } ?: Int.MAX_VALUE }
        }
    }

    override suspend fun deleteBotMediaPreviews(
        botUserId: Long,
        languageCode: String,
        fileIds: List<Int>,
    ): Either<TelegramError, Unit> = client.request(
        DeleteBotMediaPreviews(botUserId = botUserId, languageCode = languageCode, fileIds = fileIds),
    ).map { editPreviews(botUserId, languageCode) { previews -> previews.filterNot { fileIds.any(it::hasFile) } } }

    private suspend fun loadOwnedBots() {
        client.request(GetOwnedBots).onRight { owned -> edit { it.copy(ownedBotIds = owned.userIds) } }
    }

    private suspend fun loadMediaPreviews(botUserId: Long) {
        client.request(GetBotMediaPreviews(botUserId = botUserId)).onRight { found ->
            edit { it.copy(mediaPreviews = it.mediaPreviews.putting(botUserId, found.previews)) }
        }
    }

    private suspend fun loadMediaPreviewInfo(key: BotMediaPreviewsKey) {
        client.request(GetBotMediaPreviewInfo(botUserId = key.botUserId, languageCode = key.languageCode))
            .onRight { found -> edit { it.copy(mediaPreviewInfos = it.mediaPreviewInfos.putting(key, found)) } }
    }

    // Adapted from TDLib's addBotMediaPreview: a new preview goes to the beginning, and the default list has no language.
    private fun editPreviews(
        botUserId: Long,
        languageCode: String,
        transform: (List<BotMediaPreview>) -> List<BotMediaPreview>,
    ) = edit { bots ->
        val key = BotMediaPreviewsKey(botUserId, languageCode)
        val info = bots.mediaPreviewInfos[key]
        val previews = bots.mediaPreviews[botUserId]
        bots.copy(
            mediaPreviewInfos = if (info == null) {
                bots.mediaPreviewInfos
            } else {
                bots.mediaPreviewInfos.putting(key, info.copy(previews = transform(info.previews)))
            },
            mediaPreviews = if (previews == null || languageCode.isNotEmpty()) {
                bots.mediaPreviews
            } else {
                bots.mediaPreviews.putting(botUserId, transform(previews))
            },
        )
    }

    private fun edit(transform: (BotsState) -> BotsState) = store.update { it.copy(bots = transform(it.bots)) }
}
