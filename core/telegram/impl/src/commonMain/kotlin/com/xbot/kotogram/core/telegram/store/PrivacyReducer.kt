package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Session
import io.xbot.tdlib.api.Sessions
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateUnconfirmedSession
import io.xbot.tdlib.api.UpdateUserPrivacySettingRules

internal fun AccountState.reducePrivacy(action: Any): AccountState {
    val reduced = privacy.reduce(action)
    return if (reduced === privacy) this else copy(privacy = reduced)
}

@Suppress("CyclomaticComplexMethod")
private fun PrivacyState.reduce(action: Any): PrivacyState = when (action) {
    is UpdateUserPrivacySettingRules -> action.let { copy(rules = rules.putting(it.setting, it.rules)) }

    is UpdateUnconfirmedSession -> action.let { copy(unconfirmedSession = it) }

    is PrivacyAction.RulesChanged -> action.let { copy(rules = rules.putting(it.setting, it.rules)) }

    is PrivacyAction.ReadDateChanged -> action.let { copy(readDate = it.settings) }

    is PrivacyAction.NewChatChanged -> action.let { copy(newChat = it.settings) }

    is PrivacyAction.ArchiveChanged -> action.let { copy(archive = it.settings) }

    is PrivacyAction.AccountTtlChanged -> action.let { copy(accountTtl = it.ttl) }

    is PrivacyAction.AutoDeleteTimeChanged -> action.let { copy(defaultMessageAutoDeleteTime = it.time) }

    is PrivacyAction.CloseFriendsChanged -> action.let { copy(closeFriendIds = it.userIds) }

    is SessionsAction.Loaded -> action.let { copy(sessions = it.sessions) }

    is SessionsAction.Terminated -> action.let { terminated ->
        editingSessions { sessions.filter { it.id != terminated.sessionId } }
    }

    is SessionsAction.OthersTerminated -> action.let { editingSessions { sessions.filter(Session::isCurrent) } }

    is SessionsAction.Confirmed -> action.let { editingSession(it.sessionId) { copy(isUnconfirmed = false) } }

    is SessionsAction.CallsToggled -> action.let { toggled ->
        editingSession(toggled.sessionId) { copy(canAcceptCalls = toggled.canAcceptCalls) }
    }

    is SessionsAction.SecretChatsToggled -> action.let { toggled ->
        editingSession(toggled.sessionId) { copy(canAcceptSecretChats = toggled.canAcceptSecretChats) }
    }

    is SessionsAction.InactiveTtlSet -> action.let { set ->
        copy(sessions = sessions?.copy(inactiveSessionTtlDays = set.inactiveSessionTtlDays))
    }

    is WebsitesAction.Loaded -> action.let { copy(websites = it.websites) }

    is WebsitesAction.Disconnected -> action.let { gone ->
        copy(
            websites = websites?.copy(
                websites = websites.websites.filter {
                    it.id !=
                        gone.websiteId
                },
            ),
        )
    }

    is WebsitesAction.AllDisconnected -> action.let { copy(websites = websites?.copy(websites = [])) }

    else -> this
}

private fun PrivacyState.editingSessions(transform: Sessions.() -> List<Session>): PrivacyState =
    sessions?.let { copy(sessions = it.copy(sessions = it.transform())) } ?: this

private fun PrivacyState.editingSession(
    sessionId: Long,
    transform: Session.() -> Session,
): PrivacyState = editingSessions { sessions.map { if (it.id == sessionId) it.transform() else it } }
