package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.store.AccountClient
import com.xbot.kotogram.core.telegram.store.MessageKey
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@Inject
@SingleIn(AccountScope::class)
class PendingMessages(
    store: AccountClient.Store,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
) {
    val pendingMessageCount: StateFlow<Map<Long, Int>> = store.view { it.pendingMessages.messageIds }
        .map { ids -> ids.mapValues { it.value.size } }
        .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    val pendingMediaUploads: StateFlow<Map<MessageKey, Float>> = store.view { it.pendingMessages.uploads }
        .map { uploads -> uploads.mapValues { it.value.progress } }
        .stateIn(scope, SharingStarted.Eagerly, emptyMap())
}
