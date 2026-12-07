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

internal object StickersReducer : SliceReducer<StickersState>(
    AccountState::stickers,
    { state, stickers -> state.copy(stickers = stickers) },
) {
    override fun reduce(
        slice: StickersState,
        update: Update,
    ): StickersState = when (update) {
        is UpdateInstalledStickerSets -> slice.copy(
            installedStickerSetIds = slice.installedStickerSetIds.putting(update.stickerType, update.stickerSetIds),
        )

        is UpdateTrendingStickerSets -> slice.copy(
            trendingStickerSets = slice.trendingStickerSets.putting(update.stickerType, update.stickerSets),
        )

        is UpdateRecentStickers -> if (update.isAttached) slice else slice.copy(recentStickerIds = update.stickerIds)

        is UpdateFavoriteStickers -> slice.copy(favoriteStickerIds = update.stickerIds)

        is UpdateSavedAnimations -> slice.copy(savedAnimationIds = update.animationIds)

        is UpdateDiceEmojis -> slice.copy(diceEmojis = update.emojis.toPersistentList())

        is UpdateAnimationSearchParameters -> slice.copy(animationSearchParameters = update)

        else -> slice
    }
}
