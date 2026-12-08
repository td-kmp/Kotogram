package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.AffiliateType
import io.xbot.tdlib.api.AvailableGift
import io.xbot.tdlib.api.ConnectedAffiliateProgram
import io.xbot.tdlib.api.ConnectedAffiliatePrograms
import io.xbot.tdlib.api.FoundAffiliateProgram
import io.xbot.tdlib.api.FoundAffiliatePrograms
import io.xbot.tdlib.api.GiftAuctionState
import io.xbot.tdlib.api.GiftCollection
import io.xbot.tdlib.api.GiftForResale
import io.xbot.tdlib.api.GiftsForCrafting
import io.xbot.tdlib.api.GiftsForResale
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.ReceivedGift
import io.xbot.tdlib.api.ReceivedGifts
import io.xbot.tdlib.api.StarAmount
import io.xbot.tdlib.api.StarSubscription
import io.xbot.tdlib.api.StarSubscriptions
import io.xbot.tdlib.api.StarTransaction
import io.xbot.tdlib.api.StarTransactions
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal data class PaymentsState(
    val ownedStarCount: StarAmount? = null,
    val availableGifts: List<AvailableGift> = [],
    val giftCollections: PersistentMap<MessageSender, List<GiftCollection>> = persistentMapOf(),
    val giftAuctionStates: PersistentMap<Long, GiftAuctionState> = persistentMapOf(),
    val activeGiftAuctions: List<GiftAuctionState> = [],
    val starTransactions: PersistentMap<StarTransactionsKey, ListSlot<StarTransaction, StarTransactions>> =
        persistentMapOf(),
    val starSubscriptions: PersistentMap<Boolean, ListSlot<StarSubscription, StarSubscriptions>> = persistentMapOf(),
    val receivedGifts: PersistentMap<ReceivedGiftsKey, ListSlot<ReceivedGift, ReceivedGifts>> = persistentMapOf(),
    val giftsForCrafting: PersistentMap<Long, ListSlot<ReceivedGift, GiftsForCrafting>> = persistentMapOf(),
    val giftsForResale: PersistentMap<GiftsForResaleKey, ListSlot<GiftForResale, GiftsForResale>> = persistentMapOf(),
    val foundAffiliatePrograms:
    PersistentMap<FoundAffiliateProgramsKey, ListSlot<FoundAffiliateProgram, FoundAffiliatePrograms>> =
        persistentMapOf(),
    val connectedAffiliatePrograms:
    PersistentMap<AffiliateType, ListSlot<ConnectedAffiliateProgram, ConnectedAffiliatePrograms>> =
        persistentMapOf(),
) : StoreState()
