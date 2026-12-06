package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.AccountTtl
import io.xbot.tdlib.api.ArchiveChatListSettings
import io.xbot.tdlib.api.ConnectedWebsites
import io.xbot.tdlib.api.MessageAutoDeleteTime
import io.xbot.tdlib.api.NewChatPrivacySettings
import io.xbot.tdlib.api.ReadDatePrivacySettings
import io.xbot.tdlib.api.Sessions
import io.xbot.tdlib.api.UpdateUnconfirmedSession
import io.xbot.tdlib.api.UserPrivacySetting
import io.xbot.tdlib.api.UserPrivacySettingRules
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal class PrivacyState(
    val rules: PersistentMap<UserPrivacySetting, UserPrivacySettingRules> = persistentMapOf(),
    val readDate: ReadDatePrivacySettings? = null,
    val newChat: NewChatPrivacySettings? = null,
    val archive: ArchiveChatListSettings? = null,
    val accountTtl: AccountTtl? = null,
    val defaultMessageAutoDeleteTime: MessageAutoDeleteTime? = null,
    val closeFriendIds: List<Long>? = null,
    val sessions: Sessions? = null,
    val unconfirmedSession: UpdateUnconfirmedSession? = null,
    val websites: ConnectedWebsites? = null,
) {
    @Suppress("LongParameterList")
    fun copy(
        rules: PersistentMap<UserPrivacySetting, UserPrivacySettingRules> = this.rules,
        readDate: ReadDatePrivacySettings? = this.readDate,
        newChat: NewChatPrivacySettings? = this.newChat,
        archive: ArchiveChatListSettings? = this.archive,
        accountTtl: AccountTtl? = this.accountTtl,
        defaultMessageAutoDeleteTime: MessageAutoDeleteTime? = this.defaultMessageAutoDeleteTime,
        closeFriendIds: List<Long>? = this.closeFriendIds,
        sessions: Sessions? = this.sessions,
        unconfirmedSession: UpdateUnconfirmedSession? = this.unconfirmedSession,
        websites: ConnectedWebsites? = this.websites,
    ) = PrivacyState(
        rules,
        readDate,
        newChat,
        archive,
        accountTtl,
        defaultMessageAutoDeleteTime,
        closeFriendIds,
        sessions,
        unconfirmedSession,
        websites,
    )
}
