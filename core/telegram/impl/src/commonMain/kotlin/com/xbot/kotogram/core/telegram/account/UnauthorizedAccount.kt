package com.xbot.kotogram.core.telegram.account

import io.xbot.tdlib.api.AuthorizationState
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.scope.Scope

class UnauthorizedAccount internal constructor(
    val instance: TdlibInstance,
    val koinScope: Scope,
) {
    val id: AccountRecordId get() = instance.id

    val authorizationState: StateFlow<AuthorizationState?> get() = instance.authorizationState
}
