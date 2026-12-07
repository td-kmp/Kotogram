package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.AccountTtl
import io.xbot.tdlib.api.ArchiveChatListSettings
import io.xbot.tdlib.api.MessageAutoDeleteTime
import io.xbot.tdlib.api.NewChatPrivacySettings
import io.xbot.tdlib.api.ReadDatePrivacySettings
import io.xbot.tdlib.api.UserPrivacySetting
import io.xbot.tdlib.api.UserPrivacySettingRules

internal sealed interface PrivacyAction : AccountAction {
    data class RulesChanged(
        val setting: UserPrivacySetting,
        val rules: UserPrivacySettingRules,
    ) : PrivacyAction

    data class ReadDateChanged(
        val settings: ReadDatePrivacySettings,
    ) : PrivacyAction

    data class NewChatChanged(
        val settings: NewChatPrivacySettings,
    ) : PrivacyAction

    data class ArchiveChanged(
        val settings: ArchiveChatListSettings,
    ) : PrivacyAction

    data class AccountTtlChanged(
        val ttl: AccountTtl,
    ) : PrivacyAction

    data class AutoDeleteTimeChanged(
        val time: MessageAutoDeleteTime,
    ) : PrivacyAction

    data class CloseFriendsChanged(
        val userIds: List<Long>,
    ) : PrivacyAction
}
