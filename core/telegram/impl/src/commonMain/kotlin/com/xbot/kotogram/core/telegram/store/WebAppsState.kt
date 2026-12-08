package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.AttachmentMenuBot
import io.xbot.tdlib.api.FoundUsers
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf

internal data class WebAppsState(
    val attachmentMenuBots: List<AttachmentMenuBot> = [],
    val trustedMiniAppBotIds: List<Long> = [],
    val grossingBots: PersistentMap<Unit, ListSlot<Long, FoundUsers>> = persistentMapOf(),
    val sentMessageLaunchIds: PersistentSet<Long> = persistentSetOf(),
) : StoreState()
