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

internal class PaymentsState(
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
) {
    @Suppress("LongParameterList")
    fun copy(
        ownedStarCount: StarAmount? = this.ownedStarCount,
        starTransactions: PersistentMap<StarTransactionsKey, StarTransactions> = this.starTransactions,
        starSubscriptions: PersistentMap<Boolean, StarSubscriptions> = this.starSubscriptions,
        availableGifts: List<AvailableGift> = this.availableGifts,
        receivedGifts: PersistentMap<ReceivedGiftsKey, ReceivedGifts> = this.receivedGifts,
        giftCollections: PersistentMap<MessageSender, List<GiftCollection>> = this.giftCollections,
        giftsForResale: PersistentMap<GiftsForResaleKey, GiftsForResale> = this.giftsForResale,
        giftsForCrafting: PersistentMap<Long, GiftsForCrafting> = this.giftsForCrafting,
        giftAuctionStates: PersistentMap<Long, GiftAuctionState> = this.giftAuctionStates,
        activeGiftAuctions: List<GiftAuctionState> = this.activeGiftAuctions,
        foundAffiliatePrograms: PersistentMap<FoundAffiliateProgramsKey, FoundAffiliatePrograms> =
            this.foundAffiliatePrograms,
        connectedAffiliatePrograms: PersistentMap<AffiliateType, ConnectedAffiliatePrograms> =
            this.connectedAffiliatePrograms,
    ) = PaymentsState(
        ownedStarCount,
        starTransactions,
        starSubscriptions,
        availableGifts,
        receivedGifts,
        giftCollections,
        giftsForResale,
        giftsForCrafting,
        giftAuctionStates,
        activeGiftAuctions,
        foundAffiliatePrograms,
        connectedAffiliatePrograms,
    )
}
