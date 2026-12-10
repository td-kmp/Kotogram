package com.xbot.kotogram.core.telegram.store

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.di.AccountScope
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.TdLib
import io.xbot.tdlib.api.AuthorizationState
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAuthorizationState
import io.xbot.tdlib.client.SuspendTdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

// Adapted from Telegram X's Tdlib: the account's TDLib instance, which hands each update to its store in order.
@Inject
@SingleIn(AccountScope::class)
class AccountClient(
    tdLib: TdLib,
    @ForScope(AccountScope::class) scope: CoroutineScope,
    private val store: Store,
) : SuspendTdClient(tdLib, Job(scope.coroutineContext[Job])) {
    internal val updates: SharedFlow<Update>
        field = MutableSharedFlow(extraBufferCapacity = Int.MAX_VALUE)

    internal val authorizationState: StateFlow<AuthorizationState?>
        field = MutableStateFlow<AuthorizationState?>(null)

    override fun onUpdate(update: Update) {
        store.apply(update)
        if (update is UpdateAuthorizationState) authorizationState.value = update.authorizationState
        val _ = updates.tryEmit(update)
    }

    // Adapted from TelegramCore's AccountStateManager: TDLib's updates in order, and this account's own changes.
    @Inject
    @SingleIn(AccountScope::class)
    class Store {
        internal val state: StateFlow<AccountState>
            field = MutableStateFlow(AccountState())

        internal fun apply(update: Update) {
            runCatching { state.update { reduce(it, update) } }
                .onFailure { Logger.e(it) { "${update::class.simpleName} wasn't applied" } }
        }

        internal fun update(transform: (AccountState) -> AccountState) = state.update(transform)

        companion object {
            internal fun reduce(
                state: AccountState,
                update: Update,
            ): AccountState = REDUCERS.fold(state) { reduced, reduce -> reduced.reduce(update) }

            private val REDUCERS: List<AccountState.(Update) -> AccountState> = [
                AccountState::reducePeers,
                AccountState::reduceChatLists,
                AccountState::reduceChats,
                AccountState::reduceForumTopics,
                AccountState::reduceChatActivities,
                AccountState::reduceActiveStories,
                AccountState::reduceNotificationSettings,
                AccountState::reduceNotifications,
                AccountState::reduceStickers,
                AccountState::reduceLiveLocations,
                AccountState::reduceContacts,
                AccountState::reduceReactions,
                AccountState::reduceSpeechRecognition,
                AccountState::reduceOnlineMemberCounts,
                AccountState::reducePayments,
                AccountState::reduceAccountData,
                AccountState::reducePrivacy,
                AccountState::reduceThemes,
                AccountState::reduceStories,
                AccountState::reduceStoryLists,
                AccountState::reduceWebApps,
                AccountState::reduceBots,
                AccountState::reduceAiCompose,
                AccountState::reduceCalls,
                AccountState::reduceGroupCalls,
                AccountState::reduceNotices,
                AccountState::reduceWallet,
                AccountState::reduceOptions,
                AccountState::reducePendingMessages,
                AccountState::reduceConnectionState,
                AccountState::reduceFiles,
            ]
        }
    }
}
