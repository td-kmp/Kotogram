package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.di.AccountGraph
import io.xbot.tdlib.api.AuthorizationState
import io.xbot.tdlib.api.AuthorizationStateClosed
import io.xbot.tdlib.api.AuthorizationStateLoggingOut
import io.xbot.tdlib.api.Destroy
import io.xbot.tdlib.api.LogOut
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

val AccountGraph.authorizationState: StateFlow<AuthorizationState?>
    get() = client.authorizationState

// Adapted from TDLib's AuthManager::log_out: it answers after the server, but stores the log-out and says so at once.
internal suspend fun AccountGraph.logOut() {
    coroutineScope.launch { client.request(LogOut) }
    client.authorizationState.first { it is AuthorizationStateLoggingOut || it is AuthorizationStateClosed }
}

// Adapted from TDLib's AuthManager: a log-out destroys the files itself once the server has ended the session.
internal suspend fun AccountGraph.destroy() {
    val state = client.authorizationState.value
    if (state !is AuthorizationStateClosed) {
        if (state !is AuthorizationStateLoggingOut) client.request(Destroy)
        client.authorizationState.first { it is AuthorizationStateClosed }
    }
    close()
}
