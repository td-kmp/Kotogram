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
    val starTransactions: PersistentMap<StarTransactionsKey, StarTransactions> = persistentMapOf(),
    val starSubscriptions: PersistentMap<Boolean, StarSubscriptions> = persistentMapOf(),
    val availableGifts: List<AvailableGift> = [],
    val receivedGifts: PersistentMap<ReceivedGiftsKey, ReceivedGifts> = persistentMapOf(),
    val giftCollections: PersistentMap<MessageSender, List<GiftCollection>> = persistentMapOf(),
    val giftsForResale: PersistentMap<GiftsForResaleKey, GiftsForResale> = persistentMapOf(),
    val giftsForCrafting: PersistentMap<Long, GiftsForCrafting> = persistentMapOf(),
    val giftAuctionStates: PersistentMap<Long, GiftAuctionState> = persistentMapOf(),
    val activeGiftAuctions: List<GiftAuctionState> = [],
    val foundAffiliatePrograms: PersistentMap<FoundAffiliateProgramsKey, FoundAffiliatePrograms> = persistentMapOf(),
    val connectedAffiliatePrograms: PersistentMap<AffiliateType, ConnectedAffiliatePrograms> = persistentMapOf(),
) : StoreState()
