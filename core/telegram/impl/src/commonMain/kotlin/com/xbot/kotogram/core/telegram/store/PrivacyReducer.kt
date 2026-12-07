package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Session
import io.xbot.tdlib.api.Sessions
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateUnconfirmedSession
import io.xbot.tdlib.api.UpdateUserPrivacySettingRules

internal val PrivacyReducer = reducer(AccountState::privacy, { copy(privacy = it) }) {
    on<UpdateUserPrivacySettingRules> { copy(rules = rules.putting(it.setting, it.rules)) }

    on<UpdateUnconfirmedSession> { copy(unconfirmedSession = it) }

    on<PrivacyAction.RulesChanged> { copy(rules = rules.putting(it.setting, it.rules)) }
    on<PrivacyAction.ReadDateChanged> { copy(readDate = it.settings) }
    on<PrivacyAction.NewChatChanged> { copy(newChat = it.settings) }
    on<PrivacyAction.ArchiveChanged> { copy(archive = it.settings) }
    on<PrivacyAction.AccountTtlChanged> { copy(accountTtl = it.ttl) }
    on<PrivacyAction.AutoDeleteTimeChanged> { copy(defaultMessageAutoDeleteTime = it.time) }
    on<PrivacyAction.CloseFriendsChanged> { copy(closeFriendIds = it.userIds) }

    on<SessionsAction.Loaded> { copy(sessions = it.sessions) }
    on<SessionsAction.Terminated> { terminated ->
        editingSessions { sessions.filter { it.id != terminated.sessionId } }
    }
    on<SessionsAction.OthersTerminated> { editingSessions { sessions.filter(Session::isCurrent) } }
    on<SessionsAction.Confirmed> { editingSession(it.sessionId) { copy(isUnconfirmed = false) } }
    on<SessionsAction.CallsToggled> { toggled ->
        editingSession(toggled.sessionId) { copy(canAcceptCalls = toggled.canAcceptCalls) }
    }
    on<SessionsAction.SecretChatsToggled> { toggled ->
        editingSession(toggled.sessionId) { copy(canAcceptSecretChats = toggled.canAcceptSecretChats) }
    }
    on<SessionsAction.InactiveTtlSet> { set ->
        copy(sessions = sessions?.copy(inactiveSessionTtlDays = set.inactiveSessionTtlDays))
    }

    on<WebsitesAction.Loaded> { copy(websites = it.websites) }
    on<WebsitesAction.Disconnected> { gone ->
        copy(
            websites = websites?.copy(
                websites = websites.websites.filter {
                    it.id !=
                        gone.websiteId
                },
            ),
        )
    }
    on<WebsitesAction.AllDisconnected> { copy(websites = websites?.copy(websites = [])) }
}

private fun PrivacyState.editingSessions(transform: Sessions.() -> List<Session>): PrivacyState =
    sessions?.let { copy(sessions = it.copy(sessions = it.transform())) } ?: this

private fun PrivacyState.editingSession(
    sessionId: Long,
    transform: Session.() -> Session,
): PrivacyState = editingSessions { sessions.map { if (it.id == sessionId) it.transform() else it } }
