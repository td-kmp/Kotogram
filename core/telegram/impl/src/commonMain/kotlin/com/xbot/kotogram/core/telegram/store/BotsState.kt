package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.BotMediaPreview
import io.xbot.tdlib.api.BotMediaPreviewInfo
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal data class BotsState(
    val ownedBotIds: List<Long>? = null,
    val mediaPreviews: PersistentMap<Long, List<BotMediaPreview>> = persistentMapOf(),
    val mediaPreviewInfos: PersistentMap<BotMediaPreviewsKey, BotMediaPreviewInfo> = persistentMapOf(),
    val allowedUsernamePremiumSuffixes: List<String> = [],
) : StoreState()
