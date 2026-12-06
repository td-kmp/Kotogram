package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.StickerType
import io.xbot.tdlib.api.TrendingStickerSets
import io.xbot.tdlib.api.UpdateAnimationSearchParameters
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

internal class StickersState(
    val installedStickerSetIds: PersistentMap<StickerType, List<Long>> = persistentMapOf(),
    val trendingStickerSets: PersistentMap<StickerType, TrendingStickerSets> = persistentMapOf(),
    val recentStickerIds: List<Int>? = null,
    val favoriteStickerIds: List<Int>? = null,
    val savedAnimationIds: List<Int>? = null,
    val diceEmojis: PersistentList<String> = persistentListOf(),
    val animationSearchParameters: UpdateAnimationSearchParameters? = null,
) {
    @Suppress("LongParameterList")
    fun copy(
        installedStickerSetIds: PersistentMap<StickerType, List<Long>> = this.installedStickerSetIds,
        trendingStickerSets: PersistentMap<StickerType, TrendingStickerSets> = this.trendingStickerSets,
        recentStickerIds: List<Int>? = this.recentStickerIds,
        favoriteStickerIds: List<Int>? = this.favoriteStickerIds,
        savedAnimationIds: List<Int>? = this.savedAnimationIds,
        diceEmojis: PersistentList<String> = this.diceEmojis,
        animationSearchParameters: UpdateAnimationSearchParameters? = this.animationSearchParameters,
    ) = StickersState(
        installedStickerSetIds,
        trendingStickerSets,
        recentStickerIds,
        favoriteStickerIds,
        savedAnimationIds,
        diceEmojis,
        animationSearchParameters,
    )
}
