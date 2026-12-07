package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.MessageKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

internal class PendingMessages(
    store: AccountStore,
    instance: TdlibInstance,
) {
    val pendingMessageCount: StateFlow<Map<Long, Int>> = store.view { it.pendingMessages.messageIds }
        .map { ids -> ids.mapValues { it.value.size } }
        .stateIn(instance.scope, SharingStarted.Eagerly, emptyMap())

    val pendingMediaUploads: StateFlow<Map<MessageKey, Float>> = store.view { it.pendingMessages.uploads }
        .map { uploads -> uploads.mapValues { it.value.progress } }
        .stateIn(instance.scope, SharingStarted.Eagerly, emptyMap())
}
