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

internal object StickersReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        val stickers = state.stickers
        val reduced = when (update) {
            is UpdateInstalledStickerSets -> stickers.copy(
                installedStickerSetIds = stickers.installedStickerSetIds.putting(
                    update.stickerType,
                    update.stickerSetIds,
                ),
            )

            is UpdateTrendingStickerSets -> stickers.copy(
                trendingStickerSets = stickers.trendingStickerSets.putting(update.stickerType, update.stickerSets),
            )

            is UpdateRecentStickers -> if (update.isAttached) stickers else stickers.copy(
                recentStickerIds = update.stickerIds,
            )

            is UpdateFavoriteStickers -> stickers.copy(favoriteStickerIds = update.stickerIds)

            is UpdateSavedAnimations -> stickers.copy(savedAnimationIds = update.animationIds)

            is UpdateDiceEmojis -> stickers.copy(diceEmojis = update.emojis.toPersistentList())

            is UpdateAnimationSearchParameters -> stickers.copy(animationSearchParameters = update)

            else -> return state
        }
        return state.copy(stickers = reduced)
    }
}
