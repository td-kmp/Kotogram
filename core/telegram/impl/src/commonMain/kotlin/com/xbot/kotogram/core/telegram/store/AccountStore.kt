package com.xbot.kotogram.core.telegram.store

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.di.AccountScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ExposeImplBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Adapted from Redux's store and TelegramCore's AccountStateManager: every change of the account is an action.
@ExposeImplBinding
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
class AccountStore(
    private val client: TdClient,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
) : ManagedOperation {
    internal val state: StateFlow<AccountState>
        field = MutableStateFlow(AccountState())

    internal val changes: SharedFlow<StoreChange>
        field = MutableSharedFlow(extraBufferCapacity = Int.MAX_VALUE)

    override fun start() {
        // Workaround: tdlib-kmp#18. Applied inside the receive loop's tryEmit, before any later answer completes.
        scope.launch(Dispatchers.Unconfined, CoroutineStart.UNDISPATCHED) { client.updates.collect(::apply) }
    }

    internal fun dispatch(action: AccountAction) = apply(action)

    internal inline fun <reified A : Any> actionsOf(): Flow<A> = changes.map { it.action }.filterIsInstance<A>()

    private fun apply(action: Any) {
        var before = state.value
        var after = before
        runCatching {
            state.update { current ->
                reduce(current, action).also {
                    before = current
                    after = it
                }
            }
        }
            .onFailure { Logger.e(it) { "${action::class.simpleName} wasn't applied" } }
        changes.tryEmit(StoreChange(action, before, after))
    }

    internal fun update(transform: (AccountState) -> AccountState) = state.update(transform)

    companion object {
        internal fun reduce(
            state: AccountState,
            action: Any,
        ): AccountState = REDUCERS.fold(state) { reduced, reduce -> reduced.reduce(action) }

        private val REDUCERS: List<AccountState.(Any) -> AccountState> = [
            AccountState::reducePeers,
            AccountState::reduceChatSearch,
            AccountState::reduceSponsoredMessages,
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
        ]
    }
}
