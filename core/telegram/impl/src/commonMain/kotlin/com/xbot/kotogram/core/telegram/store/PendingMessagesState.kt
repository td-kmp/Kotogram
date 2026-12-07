package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.messages.PendingUpload
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentMapOf

internal data class PendingMessagesState(
    val messageIds: PersistentMap<Long, PersistentSet<Long>> = persistentMapOf(),
    val uploads: PersistentMap<MessageKey, PendingUpload> = persistentMapOf(),
) : StoreState()
