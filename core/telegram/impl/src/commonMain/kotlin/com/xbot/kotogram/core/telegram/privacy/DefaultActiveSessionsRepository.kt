package com.xbot.kotogram.core.telegram.privacy

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.confirmingSession
import com.xbot.kotogram.core.telegram.store.terminatingOtherSessions
import com.xbot.kotogram.core.telegram.store.terminatingSession
import com.xbot.kotogram.core.telegram.store.togglingSessionCalls
import com.xbot.kotogram.core.telegram.store.togglingSessionSecretChats
import com.xbot.kotogram.core.telegram.store.withInactiveSessionTtl
import com.xbot.kotogram.core.telegram.store.withSessions
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.ConfirmSession
import io.xbot.tdlib.api.GetActiveSessions
import io.xbot.tdlib.api.Sessions
import io.xbot.tdlib.api.SetInactiveSessionTtl
import io.xbot.tdlib.api.TerminateAllOtherSessions
import io.xbot.tdlib.api.TerminateSession
import io.xbot.tdlib.api.ToggleSessionCanAcceptCalls
import io.xbot.tdlib.api.ToggleSessionCanAcceptSecretChats
import io.xbot.tdlib.api.UpdateUnconfirmedSession
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Adapted from TelegramCore's ActiveSessionsContext: reloaded whenever a new session waits for confirmation.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultActiveSessionsRepository(
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : ActiveSessionsRepository {
    override val unconfirmedSessions: StateFlow<UnconfirmedSessions> = store.state
        .map { it.privacy.unconfirmedSession }
        .distinctUntilChanged { old, new -> old === new }
        .map { unconfirmed(it) }
        .stateIn(scope, SharingStarted.Eagerly, unconfirmed(store.state.value.privacy.unconfirmedSession))

    override fun activeSessions(): Flow<Sessions?> = channelFlow {
        launch {
            store.view { it.privacy.unconfirmedSession }.collect {
                client.request(GetActiveSessions).onRight { sessions ->
                    store.update { state -> state.copy(privacy = state.privacy.withSessions(sessions)) }
                }
            }
        }
        store.view { it.privacy.sessions }.collect { send(it) }
    }

    override suspend fun terminateSession(sessionId: Long): Either<TelegramError, Unit> =
        client.request(TerminateSession(sessionId = sessionId)).map {
            store.update { state -> state.copy(privacy = state.privacy.terminatingSession(sessionId)) }
        }

    override suspend fun terminateAllOtherSessions(): Either<TelegramError, Unit> =
        client.request(TerminateAllOtherSessions).map {
            store.update { state -> state.copy(privacy = state.privacy.terminatingOtherSessions()) }
        }

    override suspend fun confirmSession(sessionId: Long): Either<TelegramError, Unit> =
        client.request(ConfirmSession(sessionId = sessionId)).map {
            store.update { state -> state.copy(privacy = state.privacy.confirmingSession(sessionId)) }
        }

    override suspend fun toggleSessionCanAcceptCalls(
        sessionId: Long,
        canAcceptCalls: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(ToggleSessionCanAcceptCalls(sessionId = sessionId, canAcceptCalls = canAcceptCalls)).map {
            store.update { state ->
                state.copy(privacy = state.privacy.togglingSessionCalls(sessionId, canAcceptCalls))
            }
        }

    override suspend fun toggleSessionCanAcceptSecretChats(
        sessionId: Long,
        canAcceptSecretChats: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleSessionCanAcceptSecretChats(sessionId = sessionId, canAcceptSecretChats = canAcceptSecretChats),
    ).map {
        store.update { state ->
            state.copy(privacy = state.privacy.togglingSessionSecretChats(sessionId, canAcceptSecretChats))
        }
    }

    override suspend fun setInactiveSessionTtl(inactiveSessionTtlDays: Int): Either<TelegramError, Unit> =
        client.request(SetInactiveSessionTtl(inactiveSessionTtlDays = inactiveSessionTtlDays)).map {
            store.update { state -> state.copy(privacy = state.privacy.withInactiveSessionTtl(inactiveSessionTtlDays)) }
        }

    private fun unconfirmed(update: UpdateUnconfirmedSession?) =
        UnconfirmedSessions(latest = update?.session, count = update?.unconfirmedSessionCount ?: 0)
}
