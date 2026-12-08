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
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Adapted from TelegramCore's AccountStateManager: TDLib's updates in order, and this account's own changes.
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

    override fun start() {
        // Workaround: tdlib-kmp#18. Applied inside the receive loop's tryEmit, before any later answer completes.
        scope.launch(Dispatchers.Unconfined, CoroutineStart.UNDISPATCHED) { client.updates.collect(::apply) }
    }

    private fun apply(update: Update) {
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
