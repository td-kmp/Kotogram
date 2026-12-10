package com.xbot.kotogram.shared

import com.xbot.kotogram.core.resources.extensions.toLocalization
import com.xbot.kotogram.core.telegram.account.Accounts
import com.xbot.kotogram.core.telegram.account.ActiveAccounts
import com.xbot.kotogram.core.telegram.extensions.authorizationState
import com.xbot.kotogram.core.telegram.extensions.isLoginStep
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Inject
@SingleIn(AppScope::class)
class KotogramAppStateHolder(
    private val accounts: Accounts,
    localization: LocalizationRepository,
    @ForScope(AppScope::class) private val appScope: CoroutineScope,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<KotogramAppState> = combine(
        localization.state,
        accounts.active.flatMapLatest(::routes),
    ) { language, routes ->
        val current = language.toLocalization()
        if (current == null || routes.isEmpty()) KotogramAppState.Loading else KotogramAppState.Ready(current, routes)
    }.stateIn(appScope, SharingStarted.Eagerly, KotogramAppState.Loading)

    fun cancelSignIn() {
        appScope.launch { accounts.cancelNewAuth() }
    }

    private fun routes(active: ActiveAccounts): Flow<List<AccountRoute>> {
        val signedIn = active.primary?.let(AccountRoute::SignedIn)
        val signIn = active.signIn ?: return flowOf(listOfNotNull(signedIn))
        return signIn.authorizationState
            .runningFold(false) { started, state -> started || state.isLoginStep }
            .distinctUntilChanged()
            .map { started -> listOfNotNull(signedIn, AccountRoute.SignIn(signIn).takeIf { started }) }
    }
}
