package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.di.AccountGraph
import io.xbot.tdlib.api.AuthorizationState
import kotlinx.coroutines.flow.StateFlow

class Account internal constructor(
    val graph: AccountGraph,
    val userId: Long,
    val isPremium: StateFlow<Boolean>,
) {
    val id: AccountRecordId get() = graph.id

    val authorizationState: StateFlow<AuthorizationState?> get() = graph.client.authorizationState
}
