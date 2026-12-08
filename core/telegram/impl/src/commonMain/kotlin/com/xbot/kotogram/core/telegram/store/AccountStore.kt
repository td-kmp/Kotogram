@file:OptIn(ExperimentalAtomicApi::class)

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
import kotlinx.collections.immutable.persistentMapOf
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
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.update
import kotlin.reflect.KClass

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

    companion object {
        internal fun reduce(
            state: AccountState,
            action: Any,
        ): AccountState = routesOf(action).fold(state) { reduced, route -> route(reduced, action) }

        private val routes = AtomicReference(persistentMapOf<KClass<*>, List<(AccountState, Any) -> AccountState>>())

        // Adapted from redux-kotlin's routed reducers: an action reaches only the cases of its type, found once a type.
        private fun routesOf(action: Any): List<(AccountState, Any) -> AccountState> =
            routes.load()[action::class] ?: REDUCERS
                .flatMap { reducer -> reducer.routes.filterKeys { it.isInstance(action) }.values }
                .also { found -> routes.update { it.putting(action::class, found) } }

        private val REDUCERS: List<Reducer<*>> = [
            PeersReducer,
            ChatSearchReducer,
            SponsoredMessagesReducer,
            ChatListsReducer,
            ChatsReducer,
            ForumTopicsReducer,
            ChatActivitiesReducer,
            ActiveStoriesReducer,
            NotificationSettingsReducer,
            NotificationsReducer,
            StickersReducer,
            LiveLocationsReducer,
            ContactsReducer,
            ReactionsReducer,
            SpeechRecognitionReducer,
            OnlineMemberCountsReducer,
            PaymentsReducer,
            AccountDataReducer,
            PrivacyReducer,
            ThemesReducer,
            StoriesReducer,
            StoryListsReducer,
            WebAppsReducer,
            BotsReducer,
            AiComposeReducer,
            CallsReducer,
            GroupCallsReducer,
            NoticesReducer,
            WalletReducer,
            OptionsReducer,
            PendingMessagesReducer,
            ConnectionStateReducer,
        ]
    }
}
