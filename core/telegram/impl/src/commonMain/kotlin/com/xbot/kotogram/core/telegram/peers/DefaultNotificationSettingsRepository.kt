package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.AddSavedNotificationSound
import io.xbot.tdlib.api.ChatNotificationSettings
import io.xbot.tdlib.api.GetChatNotificationSettingsExceptions
import io.xbot.tdlib.api.GetSavedNotificationSounds
import io.xbot.tdlib.api.GetScopeNotificationSettings
import io.xbot.tdlib.api.GetStoryNotificationSettingsExceptions
import io.xbot.tdlib.api.InputFile
import io.xbot.tdlib.api.NotificationSettingsScope
import io.xbot.tdlib.api.NotificationSound
import io.xbot.tdlib.api.ReactionNotificationSettings
import io.xbot.tdlib.api.RemoveSavedNotificationSound
import io.xbot.tdlib.api.ResetAllNotificationSettings
import io.xbot.tdlib.api.ScopeNotificationSettings
import io.xbot.tdlib.api.SetChatNotificationSettings
import io.xbot.tdlib.api.SetForumTopicNotificationSettings
import io.xbot.tdlib.api.SetReactionNotificationSettings
import io.xbot.tdlib.api.SetScopeNotificationSettings
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's notification settings in TelegramEngine.Peers and its global notification settings.
@Suppress("TooManyFunctions")
internal class DefaultNotificationSettingsRepository(
    store: AccountStore,
    instance: TdlibInstance,
    private val client: TdClient,
) : NotificationSettingsRepository {
    override val scopeNotificationSettings: StateFlow<Map<NotificationSettingsScope, ScopeNotificationSettings>> =
        store.state
            .map { it.scopeNotificationSettings }
            .distinctUntilChanged { old, new -> old === new }
            .stateIn(instance.scope, SharingStarted.Eagerly, store.state.value.scopeNotificationSettings)

    override val reactionNotificationSettings: StateFlow<ReactionNotificationSettings?> = store.state
        .map { it.reactionNotificationSettings }
        .distinctUntilChanged { old, new -> old === new }
        .stateIn(instance.scope, SharingStarted.Eagerly, store.state.value.reactionNotificationSettings)

    override val savedNotificationSoundIds: StateFlow<List<Long>> = store.state
        .map { it.savedNotificationSoundIds }
        .distinctUntilChanged { old, new -> old === new }
        .stateIn(instance.scope, SharingStarted.Eagerly, store.state.value.savedNotificationSoundIds)

    override suspend fun setChatNotificationSettings(
        chatId: Long,
        notificationSettings: ChatNotificationSettings,
    ): Either<TelegramError, Unit> =
        client.request(SetChatNotificationSettings(chatId = chatId, notificationSettings = notificationSettings)).map {
        }

    override suspend fun setForumTopicNotificationSettings(
        chatId: Long,
        forumTopicId: Int,
        notificationSettings: ChatNotificationSettings,
    ): Either<TelegramError, Unit> = client.request(
        SetForumTopicNotificationSettings(
            chatId = chatId,
            forumTopicId = forumTopicId,
            notificationSettings = notificationSettings,
        ),
    ).map { }

    override suspend fun getScopeNotificationSettings(
        scope: NotificationSettingsScope,
    ): Either<TelegramError, ScopeNotificationSettings> = client.request(GetScopeNotificationSettings(scope = scope))

    override suspend fun setScopeNotificationSettings(
        scope: NotificationSettingsScope,
        notificationSettings: ScopeNotificationSettings,
    ): Either<TelegramError, Unit> =
        client.request(SetScopeNotificationSettings(scope = scope, notificationSettings = notificationSettings)).map { }

    override suspend fun setReactionNotificationSettings(
        notificationSettings: ReactionNotificationSettings,
    ): Either<TelegramError, Unit> =
        client.request(SetReactionNotificationSettings(notificationSettings = notificationSettings)).map { }

    override suspend fun getChatNotificationSettingsExceptions(
        scope: NotificationSettingsScope?,
        compareSound: Boolean,
    ): Either<TelegramError, List<Long>> = client.request(
        GetChatNotificationSettingsExceptions(scope = scope, compareSound = compareSound),
    ).map { it.chatIds }

    override suspend fun getStoryNotificationSettingsExceptions(): Either<TelegramError, List<Long>> =
        client.request(GetStoryNotificationSettingsExceptions).map { it.chatIds }

    override suspend fun resetAllNotificationSettings(): Either<TelegramError, Unit> =
        client.request(ResetAllNotificationSettings).map { }

    override suspend fun getSavedNotificationSounds(): Either<TelegramError, List<NotificationSound>> =
        client.request(GetSavedNotificationSounds).map { it.notificationSounds }

    override suspend fun addSavedNotificationSound(sound: InputFile): Either<TelegramError, NotificationSound> =
        client.request(AddSavedNotificationSound(sound = sound))

    override suspend fun removeSavedNotificationSound(notificationSoundId: Long): Either<TelegramError, Unit> =
        client.request(RemoveSavedNotificationSound(notificationSoundId = notificationSoundId)).map { }
}
