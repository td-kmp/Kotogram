package com.xbot.kotogram.core.telegram.account

import io.xbot.tdlib.api.AuthorizationState
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.scope.Scope

class Account internal constructor(
    val instance: TdlibInstance,
    val userId: Long,
    val isPremium: StateFlow<Boolean>,
) {
    val id: AccountRecordId get() = instance.id

    val koinScope: Scope get() = instance.koinScope

    val authorizationState: StateFlow<AuthorizationState?> get() = instance.authorizationState
}
