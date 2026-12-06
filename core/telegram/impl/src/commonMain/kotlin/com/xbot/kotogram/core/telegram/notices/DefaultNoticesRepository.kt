package com.xbot.kotogram.core.telegram.notices

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.refreshedView
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.AgeVerificationParameters
import io.xbot.tdlib.api.GetApplicationConfig
import io.xbot.tdlib.api.HideSuggestedAction
import io.xbot.tdlib.api.JsonValue
import io.xbot.tdlib.api.SuggestedAction
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's TelegramEngine.Notices and its AppConfiguration, over TDLib's suggested actions.
internal class DefaultNoticesRepository(
    private val store: AccountStore,
    private val instance: TdlibInstance,
    private val client: TdClient,
) : NoticesRepository {
    override val suggestedActions: StateFlow<List<SuggestedAction>> = view { it.notices.suggestedActions }

    override val freezeState: StateFlow<FreezeState> = view { it.notices.freezeState }

    override val ageVerificationParameters: StateFlow<AgeVerificationParameters?> =
        view { it.notices.ageVerificationParameters }

    override fun applicationConfig(): Flow<JsonValue?> = store.refreshedView({ it.notices.applicationConfig }) {
        client.request(GetApplicationConfig).onRight { config ->
            store.update { it.copy(notices = it.notices.copy(applicationConfig = config)) }
        }
    }

    override suspend fun hideSuggestedAction(action: SuggestedAction): Either<TelegramError, Unit> =
        client.request(HideSuggestedAction(action = action)).map { }

    private fun <T> view(read: (AccountState) -> T): StateFlow<T> = store.state
        .map(read)
        .distinctUntilChanged { old, new -> old === new }
        .stateIn(instance.scope, SharingStarted.Eagerly, read(store.state.value))
}
