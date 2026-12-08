package com.xbot.kotogram.core.telegram.notices

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.cached
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.stateView
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.withApplicationConfig
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AgeVerificationParameters
import io.xbot.tdlib.api.GetApplicationConfig
import io.xbot.tdlib.api.HideSuggestedAction
import io.xbot.tdlib.api.JsonValue
import io.xbot.tdlib.api.SuggestedAction
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's TelegramEngine.Notices and its AppConfiguration, over TDLib's suggested actions.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultNoticesRepository(
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : NoticesRepository {
    override val suggestedActions: StateFlow<List<SuggestedAction>> =
        store.stateView(scope) { it.notices.suggestedActions }

    override val freezeState: StateFlow<FreezeState> = store.stateView(scope) { it.notices.freezeState }

    override val ageVerificationParameters: StateFlow<AgeVerificationParameters?> =
        store.stateView(scope) { it.notices.ageVerificationParameters }

    override fun applicationConfig(): Flow<Loadable<JsonValue>> = store.cached({
        it.notices.applicationConfig
    }, asksAgain = true) {
        client.request(GetApplicationConfig).onRight { config ->
            store.update { state -> state.copy(notices = state.notices.withApplicationConfig(config)) }
        }
    }

    override suspend fun hideSuggestedAction(action: SuggestedAction): Either<TelegramError, Unit> =
        client.request(HideSuggestedAction(action = action)).map { }
}
