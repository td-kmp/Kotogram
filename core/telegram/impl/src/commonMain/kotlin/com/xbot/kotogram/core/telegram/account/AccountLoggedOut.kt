package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ExposeImplBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.AuthorizationStateLoggingOut
import io.xbot.tdlib.api.UpdateAuthorizationState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Adapted from TelegramCore's Account.loggedOut: it stays once TDLib has begun to log out, however fast it closes.
@ExposeImplBinding
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
class AccountLoggedOut(
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val store: AccountStore,
) : ManagedOperation {
    val loggedOut: StateFlow<Boolean>
        field = MutableStateFlow(false)

    override fun start() {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            store.actionsOf<UpdateAuthorizationState>().collect { update ->
                if (update.authorizationState is AuthorizationStateLoggingOut) loggedOut.value = true
            }
        }
    }
}
