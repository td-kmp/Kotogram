package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.AuthorizationStateLoggingOut
import io.xbot.tdlib.api.UpdateAuthorizationState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Adapted from TelegramCore's Account.loggedOut: it stays once TDLib has begun to log out, however fast it closes.
internal class AccountLoggedOut(
    private val store: AccountStore,
) : ManagedOperation {
    val loggedOut: StateFlow<Boolean>
        field = MutableStateFlow(false)

    override fun start(instance: TdlibInstance) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            store.actionsOf<UpdateAuthorizationState>().collect { update ->
                if (update.authorizationState is AuthorizationStateLoggingOut) loggedOut.value = true
            }
        }
    }
}
