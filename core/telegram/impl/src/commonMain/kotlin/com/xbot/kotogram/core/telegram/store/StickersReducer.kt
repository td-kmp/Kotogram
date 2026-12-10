package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAnimationSearchParameters
import io.xbot.tdlib.api.UpdateDiceEmojis
import io.xbot.tdlib.api.UpdateFavoriteStickers
import io.xbot.tdlib.api.UpdateInstalledStickerSets
import io.xbot.tdlib.api.UpdateRecentStickers
import io.xbot.tdlib.api.UpdateSavedAnimations
import io.xbot.tdlib.api.UpdateTrendingStickerSets
import kotlinx.collections.immutable.toPersistentList

internal fun AccountState.reduceStickers(update: Update): AccountState {
    val reduced = stickers.reduce(update)
    return if (reduced === stickers) this else copy(stickers = reduced)
}

private fun StickersState.reduce(update: Update): StickersState = when (update) {
    is UpdateInstalledStickerSets -> {
        copy(
            installedStickerSetIds = installedStickerSetIds.putting(update.stickerType, update.stickerSetIds),
        )
    }

    is UpdateTrendingStickerSets -> {
        copy(
            trendingStickerSets = trendingStickerSets.putting(update.stickerType, update.stickerSets),
        )
    }

    is UpdateRecentStickers -> update.let { if (it.isAttached) this else copy(recentStickerIds = it.stickerIds) }

    is UpdateFavoriteStickers -> update.let { copy(favoriteStickerIds = it.stickerIds) }

    is UpdateSavedAnimations -> update.let { copy(savedAnimationIds = it.animationIds) }

    is UpdateDiceEmojis -> update.let { copy(diceEmojis = it.emojis.toPersistentList()) }

    is UpdateAnimationSearchParameters -> update.let { copy(animationSearchParameters = it) }

    else -> this
}
