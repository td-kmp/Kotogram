package com.xbot.kotogram.core.telegram.privacy

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.refreshedView
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.PrivacyAction
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AccountTtl
import io.xbot.tdlib.api.ArchiveChatListSettings
import io.xbot.tdlib.api.GetAccountTtl
import io.xbot.tdlib.api.GetArchiveChatListSettings
import io.xbot.tdlib.api.GetCloseFriends
import io.xbot.tdlib.api.GetDefaultMessageAutoDeleteTime
import io.xbot.tdlib.api.GetNewChatPrivacySettings
import io.xbot.tdlib.api.GetReadDatePrivacySettings
import io.xbot.tdlib.api.GetUserPrivacySettingRules
import io.xbot.tdlib.api.MessageAutoDeleteTime
import io.xbot.tdlib.api.NewChatPrivacySettings
import io.xbot.tdlib.api.ReadDatePrivacySettings
import io.xbot.tdlib.api.SetAccountTtl
import io.xbot.tdlib.api.SetArchiveChatListSettings
import io.xbot.tdlib.api.SetCloseFriends
import io.xbot.tdlib.api.SetDefaultMessageAutoDeleteTime
import io.xbot.tdlib.api.SetNewChatPrivacySettings
import io.xbot.tdlib.api.SetReadDatePrivacySettings
import io.xbot.tdlib.api.SetUserPrivacySettingRules
import io.xbot.tdlib.api.UserPrivacySetting
import io.xbot.tdlib.api.UserPrivacySettingRules
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow

// Adapted from TelegramCore's TelegramEngine.Privacy: what a screen asks for stays in the store for every screen.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultPrivacyRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : PrivacyRepository {
    override fun userPrivacySettingRules(setting: UserPrivacySetting): Flow<UserPrivacySettingRules?> =
        store.refreshedView({ it.privacy.rules[setting] }) {
            client.request(GetUserPrivacySettingRules(setting = setting)).onRight { rules ->
                store.dispatch(PrivacyAction.RulesChanged(setting, rules))
            }
        }

    override suspend fun setUserPrivacySettingRules(
        setting: UserPrivacySetting,
        rules: UserPrivacySettingRules,
    ): Either<TelegramError, Unit> = client.request(SetUserPrivacySettingRules(setting = setting, rules = rules)).map {
        store.dispatch(PrivacyAction.RulesChanged(setting, rules))
    }

    override fun readDatePrivacySettings(): Flow<ReadDatePrivacySettings?> = store.refreshedView({
        it.privacy.readDate
    }) {
        client.request(GetReadDatePrivacySettings).onRight { settings ->
            store.dispatch(PrivacyAction.ReadDateChanged(settings))
        }
    }

    override suspend fun setReadDatePrivacySettings(settings: ReadDatePrivacySettings): Either<TelegramError, Unit> =
        client.request(SetReadDatePrivacySettings(settings = settings)).map {
            store.dispatch(PrivacyAction.ReadDateChanged(settings))
        }

    override fun newChatPrivacySettings(): Flow<NewChatPrivacySettings?> = store.refreshedView({ it.privacy.newChat }) {
        client.request(GetNewChatPrivacySettings).onRight { settings ->
            store.dispatch(PrivacyAction.NewChatChanged(settings))
        }
    }

    override suspend fun setNewChatPrivacySettings(settings: NewChatPrivacySettings): Either<TelegramError, Unit> =
        client.request(SetNewChatPrivacySettings(settings = settings)).map {
            store.dispatch(PrivacyAction.NewChatChanged(settings))
        }

    override fun archiveChatListSettings(): Flow<ArchiveChatListSettings?> = store.refreshedView({
        it.privacy.archive
    }) {
        client.request(GetArchiveChatListSettings).onRight { settings ->
            store.dispatch(PrivacyAction.ArchiveChanged(settings))
        }
    }

    override suspend fun setArchiveChatListSettings(settings: ArchiveChatListSettings): Either<TelegramError, Unit> =
        client.request(SetArchiveChatListSettings(settings = settings)).map {
            store.dispatch(PrivacyAction.ArchiveChanged(settings))
        }

    override fun accountTtl(): Flow<AccountTtl?> = store.refreshedView({ it.privacy.accountTtl }) {
        client.request(GetAccountTtl).onRight { ttl -> store.dispatch(PrivacyAction.AccountTtlChanged(ttl)) }
    }

    override suspend fun setAccountTtl(ttl: AccountTtl): Either<TelegramError, Unit> =
        client.request(SetAccountTtl(ttl = ttl)).map { store.dispatch(PrivacyAction.AccountTtlChanged(ttl)) }

    override fun defaultMessageAutoDeleteTime(): Flow<MessageAutoDeleteTime?> =
        store.refreshedView({ it.privacy.defaultMessageAutoDeleteTime }) {
            client.request(GetDefaultMessageAutoDeleteTime).onRight { time ->
                store.dispatch(PrivacyAction.AutoDeleteTimeChanged(time))
            }
        }

    override suspend fun setDefaultMessageAutoDeleteTime(
        messageAutoDeleteTime: MessageAutoDeleteTime,
    ): Either<TelegramError, Unit> =
        client.request(SetDefaultMessageAutoDeleteTime(messageAutoDeleteTime = messageAutoDeleteTime)).map {
            store.dispatch(PrivacyAction.AutoDeleteTimeChanged(messageAutoDeleteTime))
        }

    override fun closeFriends(): Flow<List<Long>?> = store.refreshedView({ it.privacy.closeFriendIds }) {
        client.request(GetCloseFriends).onRight { friends ->
            store.dispatch(PrivacyAction.CloseFriendsChanged(friends.userIds))
        }
    }

    override suspend fun setCloseFriends(userIds: List<Long>): Either<TelegramError, Unit> =
        client.request(SetCloseFriends(userIds = userIds)).map {
            store.dispatch(PrivacyAction.CloseFriendsChanged(userIds))
        }
}
