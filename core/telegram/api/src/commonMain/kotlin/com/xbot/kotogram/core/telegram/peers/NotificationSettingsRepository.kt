package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.ChatNotificationSettings
import io.xbot.tdlib.api.InputFile
import io.xbot.tdlib.api.NotificationSettingsScope
import io.xbot.tdlib.api.NotificationSound
import io.xbot.tdlib.api.ReactionNotificationSettings
import io.xbot.tdlib.api.ScopeNotificationSettings
import kotlinx.coroutines.flow.StateFlow

@Suppress("TooManyFunctions")
interface NotificationSettingsRepository {
    val scopeNotificationSettings: StateFlow<Map<NotificationSettingsScope, ScopeNotificationSettings>>

    val reactionNotificationSettings: StateFlow<ReactionNotificationSettings?>

    val savedNotificationSoundIds: StateFlow<List<Long>>

    suspend fun setChatNotificationSettings(
        chatId: Long,
        notificationSettings: ChatNotificationSettings,
    ): Either<TelegramError, Unit>

    suspend fun setForumTopicNotificationSettings(
        chatId: Long,
        forumTopicId: Int,
        notificationSettings: ChatNotificationSettings,
    ): Either<TelegramError, Unit>

    suspend fun getScopeNotificationSettings(
        scope: NotificationSettingsScope,
    ): Either<TelegramError, ScopeNotificationSettings>

    suspend fun setScopeNotificationSettings(
        scope: NotificationSettingsScope,
        notificationSettings: ScopeNotificationSettings,
    ): Either<TelegramError, Unit>

    suspend fun setReactionNotificationSettings(
        notificationSettings: ReactionNotificationSettings,
    ): Either<TelegramError, Unit>

    suspend fun getChatNotificationSettingsExceptions(
        scope: NotificationSettingsScope?,
        compareSound: Boolean,
    ): Either<TelegramError, List<Long>>

    suspend fun getStoryNotificationSettingsExceptions(): Either<TelegramError, List<Long>>

    suspend fun resetAllNotificationSettings(): Either<TelegramError, Unit>

    suspend fun getSavedNotificationSounds(): Either<TelegramError, List<NotificationSound>>

    suspend fun addSavedNotificationSound(sound: InputFile): Either<TelegramError, NotificationSound>

    suspend fun removeSavedNotificationSound(notificationSoundId: Long): Either<TelegramError, Unit>
}
