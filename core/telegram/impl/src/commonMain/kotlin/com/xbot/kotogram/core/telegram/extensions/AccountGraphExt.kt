package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.di.AccountGraph
import io.xbot.tdlib.api.AuthorizationState
import io.xbot.tdlib.api.AuthorizationStateClosed
import io.xbot.tdlib.api.Destroy
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first

val AccountGraph.authorizationState: StateFlow<AuthorizationState?>
    get() = client.authorizationState

internal suspend fun AccountGraph.destroy() {
    if (client.authorizationState.value !is AuthorizationStateClosed) {
        client.request(Destroy)
        client.authorizationState.first { it is AuthorizationStateClosed }
    }
    close()
}
