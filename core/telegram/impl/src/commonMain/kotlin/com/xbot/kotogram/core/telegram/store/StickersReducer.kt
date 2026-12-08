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

internal fun AccountState.reduceStickers(action: Any): AccountState {
    val reduced = stickers.reduce(action)
    return if (reduced === stickers) this else copy(stickers = reduced)
}

private fun StickersState.reduce(action: Any): StickersState = when (action) {
    is UpdateInstalledStickerSets -> action.let { update ->
        copy(
            installedStickerSetIds = installedStickerSetIds.putting(update.stickerType, update.stickerSetIds),
        )
    }

    is UpdateTrendingStickerSets -> action.let { update ->
        copy(
            trendingStickerSets = trendingStickerSets.putting(update.stickerType, update.stickerSets),
        )
    }

    is UpdateRecentStickers -> action.let { if (it.isAttached) this else copy(recentStickerIds = it.stickerIds) }

    is UpdateFavoriteStickers -> action.let { copy(favoriteStickerIds = it.stickerIds) }

    is UpdateSavedAnimations -> action.let { copy(savedAnimationIds = it.animationIds) }

    is UpdateDiceEmojis -> action.let { copy(diceEmojis = it.emojis.toPersistentList()) }

    is UpdateAnimationSearchParameters -> action.let { copy(animationSearchParameters = it) }

    else -> this
}
