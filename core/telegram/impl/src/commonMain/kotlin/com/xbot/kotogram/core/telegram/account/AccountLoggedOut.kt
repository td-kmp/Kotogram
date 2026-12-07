package com.xbot.kotogram.core.telegram.account

import io.xbot.tdlib.api.AuthorizationStateLoggingOut
import io.xbot.tdlib.api.UpdateAuthorizationState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Adapted from TelegramCore's Account.loggedOut: it stays once TDLib has begun to log out, however fast it closes.
internal class AccountLoggedOut : ManagedOperation {
    val loggedOut: StateFlow<Boolean>
        field = MutableStateFlow(false)

    override fun start(instance: TdlibInstance) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            instance.client.updatesOf<UpdateAuthorizationState>().collect { update ->
                if (update.authorizationState is AuthorizationStateLoggingOut) loggedOut.value = true
            }
        }
    }
}
