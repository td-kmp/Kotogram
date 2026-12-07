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

internal val StickersReducer = reducer(AccountState::stickers, { copy(stickers = it) }) {
    on<UpdateInstalledStickerSets> { update ->
        copy(
            installedStickerSetIds = installedStickerSetIds.putting(update.stickerType, update.stickerSetIds),
        )
    }

    on<UpdateTrendingStickerSets> { update ->
        copy(
            trendingStickerSets = trendingStickerSets.putting(update.stickerType, update.stickerSets),
        )
    }

    on<UpdateRecentStickers> { if (it.isAttached) this else copy(recentStickerIds = it.stickerIds) }

    on<UpdateFavoriteStickers> { copy(favoriteStickerIds = it.stickerIds) }

    on<UpdateSavedAnimations> { copy(savedAnimationIds = it.animationIds) }

    on<UpdateDiceEmojis> { copy(diceEmojis = it.emojis.toPersistentList()) }

    on<UpdateAnimationSearchParameters> { copy(animationSearchParameters = it) }
}
