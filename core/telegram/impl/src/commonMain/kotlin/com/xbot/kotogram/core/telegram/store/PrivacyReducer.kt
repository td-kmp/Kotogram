@file:Suppress("TooManyFunctions")

package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.AccountTtl
import io.xbot.tdlib.api.ArchiveChatListSettings
import io.xbot.tdlib.api.ConnectedWebsites
import io.xbot.tdlib.api.MessageAutoDeleteTime
import io.xbot.tdlib.api.NewChatPrivacySettings
import io.xbot.tdlib.api.ReadDatePrivacySettings
import io.xbot.tdlib.api.Session
import io.xbot.tdlib.api.Sessions
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateUnconfirmedSession
import io.xbot.tdlib.api.UpdateUserPrivacySettingRules
import io.xbot.tdlib.api.UserPrivacySetting
import io.xbot.tdlib.api.UserPrivacySettingRules

internal fun AccountState.reducePrivacy(update: Update): AccountState {
    val reduced = privacy.reduce(update)
    return if (reduced === privacy) this else copy(privacy = reduced)
}

@Suppress("CyclomaticComplexMethod")
private fun PrivacyState.reduce(update: Update): PrivacyState = when (update) {
    is UpdateUserPrivacySettingRules -> update.let { copy(rules = rules.putting(it.setting, it.rules)) }
    is UpdateUnconfirmedSession -> update.let { copy(unconfirmedSession = it) }
    else -> this
}

private fun PrivacyState.editingSessions(transform: Sessions.() -> List<Session>): PrivacyState =
    sessions?.let { copy(sessions = it.copy(sessions = it.transform())) } ?: this

private fun PrivacyState.editingSession(
    sessionId: Long,
    transform: Session.() -> Session,
): PrivacyState = editingSessions { sessions.map { if (it.id == sessionId) it.transform() else it } }

internal fun PrivacyState.withWebsites(websites: ConnectedWebsites): PrivacyState = copy(websites = websites)

internal fun PrivacyState.disconnectingWebsite(websiteId: Long): PrivacyState = copy(
    websites = websites?.copy(
        websites = websites.websites.filter {
            it.id !=
                websiteId
        },
    ),
)

internal fun PrivacyState.disconnectingAllWebsites(): PrivacyState = copy(websites = websites?.copy(websites = []))

// Workaround: tdlib-kmp#18. An answer can land after a newer update, so it only fills what TDLib hasn't pushed.
internal fun PrivacyState.fillingPrivacyRules(
    setting: UserPrivacySetting,
    rules: UserPrivacySettingRules,
): PrivacyState = if (setting in this.rules) this else copy(rules = this.rules.putting(setting, rules))

internal fun PrivacyState.withReadDateSettings(settings: ReadDatePrivacySettings): PrivacyState =
    copy(readDate = settings)

internal fun PrivacyState.withNewChatSettings(settings: NewChatPrivacySettings): PrivacyState = copy(newChat = settings)

internal fun PrivacyState.withArchiveSettings(settings: ArchiveChatListSettings): PrivacyState =
    copy(archive = settings)

internal fun PrivacyState.withAccountTtl(ttl: AccountTtl): PrivacyState = copy(accountTtl = ttl)

internal fun PrivacyState.withAutoDeleteTime(time: MessageAutoDeleteTime): PrivacyState =
    copy(defaultMessageAutoDeleteTime = time)

internal fun PrivacyState.withCloseFriends(userIds: List<Long>): PrivacyState = copy(closeFriendIds = userIds)

internal fun PrivacyState.withSessions(sessions: Sessions): PrivacyState = copy(sessions = sessions)

internal fun PrivacyState.terminatingSession(sessionId: Long): PrivacyState =
    editingSessions { sessions.filter { it.id != sessionId } }

internal fun PrivacyState.terminatingOtherSessions(): PrivacyState =
    editingSessions { sessions.filter(Session::isCurrent) }

internal fun PrivacyState.confirmingSession(sessionId: Long): PrivacyState =
    editingSession(sessionId) { copy(isUnconfirmed = false) }

internal fun PrivacyState.togglingSessionCalls(
    sessionId: Long,
    canAcceptCalls: Boolean,
): PrivacyState = editingSession(sessionId) { copy(canAcceptCalls = canAcceptCalls) }

internal fun PrivacyState.togglingSessionSecretChats(
    sessionId: Long,
    canAcceptSecretChats: Boolean,
): PrivacyState = editingSession(sessionId) { copy(canAcceptSecretChats = canAcceptSecretChats) }

internal fun PrivacyState.withInactiveSessionTtl(inactiveSessionTtlDays: Int): PrivacyState =
    copy(sessions = sessions?.copy(inactiveSessionTtlDays = inactiveSessionTtlDays))
