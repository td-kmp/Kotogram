package com.xbot.kotogram.core.telegram.privacy

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.ConfirmSession
import io.xbot.tdlib.api.GetActiveSessions
import io.xbot.tdlib.api.Session
import io.xbot.tdlib.api.Sessions
import io.xbot.tdlib.api.SetInactiveSessionTtl
import io.xbot.tdlib.api.TerminateAllOtherSessions
import io.xbot.tdlib.api.TerminateSession
import io.xbot.tdlib.api.ToggleSessionCanAcceptCalls
import io.xbot.tdlib.api.ToggleSessionCanAcceptSecretChats
import io.xbot.tdlib.api.UpdateUnconfirmedSession
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Adapted from TelegramCore's ActiveSessionsContext: reloaded whenever a new session waits for confirmation.
internal class DefaultActiveSessionsRepository(
    private val store: AccountStore,
    instance: TdlibInstance,
    private val client: TdClient,
) : ActiveSessionsRepository {
    override val unconfirmedSessions: StateFlow<UnconfirmedSessions> = store.state
        .map { it.privacy.unconfirmedSession }
        .distinctUntilChanged { old, new -> old === new }
        .map { unconfirmed(it) }
        .stateIn(instance.scope, SharingStarted.Eagerly, unconfirmed(store.state.value.privacy.unconfirmedSession))

    override fun activeSessions(): Flow<Sessions?> = channelFlow {
        launch {
            store.state.map { it.privacy.unconfirmedSession }.distinctUntilChanged { old, new -> old === new }.collect {
                client.request(GetActiveSessions).onRight { sessions ->
                    store.update { state -> state.copy(privacy = state.privacy.copy(sessions = sessions)) }
                }
            }
        }
        store.state.map { it.privacy.sessions }.distinctUntilChanged { old, new -> old === new }.collect { send(it) }
    }

    override suspend fun terminateSession(sessionId: Long): Either<TelegramError, Unit> =
        client.request(TerminateSession(sessionId = sessionId)).map {
            editSessions { it.copy(sessions = it.sessions.filter { session -> session.id != sessionId }) }
        }

    override suspend fun terminateAllOtherSessions(): Either<TelegramError, Unit> =
        client.request(TerminateAllOtherSessions).map {
            editSessions { it.copy(sessions = it.sessions.filter(Session::isCurrent)) }
        }

    override suspend fun confirmSession(sessionId: Long): Either<TelegramError, Unit> =
        client.request(ConfirmSession(sessionId = sessionId)).map {
            editSession(sessionId) { it.copy(isUnconfirmed = false) }
        }

    override suspend fun toggleSessionCanAcceptCalls(
        sessionId: Long,
        canAcceptCalls: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(ToggleSessionCanAcceptCalls(sessionId = sessionId, canAcceptCalls = canAcceptCalls)).map {
            editSession(sessionId) { it.copy(canAcceptCalls = canAcceptCalls) }
        }

    override suspend fun toggleSessionCanAcceptSecretChats(
        sessionId: Long,
        canAcceptSecretChats: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleSessionCanAcceptSecretChats(sessionId = sessionId, canAcceptSecretChats = canAcceptSecretChats),
    ).map { editSession(sessionId) { it.copy(canAcceptSecretChats = canAcceptSecretChats) } }

    override suspend fun setInactiveSessionTtl(inactiveSessionTtlDays: Int): Either<TelegramError, Unit> =
        client.request(SetInactiveSessionTtl(inactiveSessionTtlDays = inactiveSessionTtlDays)).map {
            editSessions { it.copy(inactiveSessionTtlDays = inactiveSessionTtlDays) }
        }

    private fun editSession(
        sessionId: Long,
        transform: (Session) -> Session,
    ) = editSessions { sessions ->
        sessions.copy(sessions = sessions.sessions.map { if (it.id == sessionId) transform(it) else it })
    }

    private fun editSessions(transform: (Sessions) -> Sessions) = store.update { state ->
        val sessions = state.privacy.sessions
        if (sessions == null) state else state.copy(privacy = state.privacy.copy(sessions = transform(sessions)))
    }

    private fun unconfirmed(update: UpdateUnconfirmedSession?) =
        UnconfirmedSessions(latest = update?.session, count = update?.unconfirmedSessionCount ?: 0)
}
