package com.xbot.kotogram.core.telegram.account

import io.xbot.tdlib.api.AuthorizationState
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.scope.Scope

class TdlibInstance internal constructor(
    val id: AccountRecordId,
    val client: TdClient,
    val scope: CoroutineScope,
    val koinScope: Scope,
) {
    val authorizationState: StateFlow<AuthorizationState?> get() = client.authorizationState
}
