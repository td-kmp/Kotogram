package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.StickerType
import io.xbot.tdlib.api.TrendingStickerSets
import io.xbot.tdlib.api.UpdateAnimationSearchParameters
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

internal data class StickersState(
    val installedStickerSetIds: PersistentMap<StickerType, List<Long>> = persistentMapOf(),
    val trendingStickerSets: PersistentMap<StickerType, TrendingStickerSets> = persistentMapOf(),
    val recentStickerIds: List<Int>? = null,
    val favoriteStickerIds: List<Int>? = null,
    val savedAnimationIds: List<Int>? = null,
    val diceEmojis: PersistentList<String> = persistentListOf(),
    val animationSearchParameters: UpdateAnimationSearchParameters? = null,
) : StoreState()
