package com.xbot.kotogram.core.telegram.privacy

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.AccountTtl
import io.xbot.tdlib.api.ArchiveChatListSettings
import io.xbot.tdlib.api.MessageAutoDeleteTime
import io.xbot.tdlib.api.NewChatPrivacySettings
import io.xbot.tdlib.api.ReadDatePrivacySettings
import io.xbot.tdlib.api.UserPrivacySetting
import io.xbot.tdlib.api.UserPrivacySettingRules
import kotlinx.coroutines.flow.Flow

@Suppress("TooManyFunctions")
interface PrivacyRepository {
    fun userPrivacySettingRules(setting: UserPrivacySetting): Flow<Loadable<UserPrivacySettingRules>>

    suspend fun setUserPrivacySettingRules(
        setting: UserPrivacySetting,
        rules: UserPrivacySettingRules,
    ): Either<TelegramError, Unit>

    fun readDatePrivacySettings(): Flow<Loadable<ReadDatePrivacySettings>>

    suspend fun setReadDatePrivacySettings(settings: ReadDatePrivacySettings): Either<TelegramError, Unit>

    fun newChatPrivacySettings(): Flow<Loadable<NewChatPrivacySettings>>

    suspend fun setNewChatPrivacySettings(settings: NewChatPrivacySettings): Either<TelegramError, Unit>

    fun archiveChatListSettings(): Flow<Loadable<ArchiveChatListSettings>>

    suspend fun setArchiveChatListSettings(settings: ArchiveChatListSettings): Either<TelegramError, Unit>

    fun accountTtl(): Flow<Loadable<AccountTtl>>

    suspend fun setAccountTtl(ttl: AccountTtl): Either<TelegramError, Unit>

    fun defaultMessageAutoDeleteTime(): Flow<Loadable<MessageAutoDeleteTime>>

    suspend fun setDefaultMessageAutoDeleteTime(
        messageAutoDeleteTime: MessageAutoDeleteTime,
    ): Either<TelegramError, Unit>

    fun closeFriends(): Flow<Loadable<List<Long>>>

    suspend fun setCloseFriends(userIds: List<Long>): Either<TelegramError, Unit>
}
