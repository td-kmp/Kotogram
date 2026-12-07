package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.AffiliateType
import io.xbot.tdlib.api.AvailableGift
import io.xbot.tdlib.api.ConnectedAffiliatePrograms
import io.xbot.tdlib.api.FoundAffiliatePrograms
import io.xbot.tdlib.api.GiftAuctionState
import io.xbot.tdlib.api.GiftCollection
import io.xbot.tdlib.api.GiftsForCrafting
import io.xbot.tdlib.api.GiftsForResale
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.ReceivedGifts
import io.xbot.tdlib.api.StarAmount
import io.xbot.tdlib.api.StarSubscriptions
import io.xbot.tdlib.api.StarTransactions
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal data class PaymentsState(
    val ownedStarCount: StarAmount? = null,
    val availableGifts: List<AvailableGift> = [],
    val giftCollections: PersistentMap<MessageSender, List<GiftCollection>> = persistentMapOf(),
    val giftAuctionStates: PersistentMap<Long, GiftAuctionState> = persistentMapOf(),
    val activeGiftAuctions: List<GiftAuctionState> = [],
) : StoreState()
