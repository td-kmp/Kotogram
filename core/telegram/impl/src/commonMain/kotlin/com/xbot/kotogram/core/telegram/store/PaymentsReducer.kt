package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.GiftCollection
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateActiveGiftAuctions
import io.xbot.tdlib.api.UpdateGiftAuctionState
import io.xbot.tdlib.api.UpdateOwnedStarCount

internal val PaymentsReducer = reducer(AccountState::payments, { copy(payments = it) }) {
    on<UpdateOwnedStarCount> { copy(ownedStarCount = it.starAmount) }

    on<UpdateGiftAuctionState> { update ->
        copy(
            giftAuctionStates = giftAuctionStates.putting(update.state.gift.id, update.state),
        )
    }

    on<PaymentsAction.GiftAuctionLoaded> {
        copy(giftAuctionStates = giftAuctionStates.putting(it.state.gift.id, it.state))
    }

    on<PaymentsAction.AvailableGiftsLoaded> { copy(availableGifts = it.gifts) }

    on<GiftCollectionsAction.Loaded> { editingCollections(it.ownerId) { _ -> it.collections } }
    on<GiftCollectionsAction.Created> { created -> editingCollections(created.ownerId) { it + created.collection } }
    on<GiftCollectionsAction.Reordered> { reordered ->
        editingCollections(reordered.ownerId) { collections ->
            val ordered = reordered.collectionIds.mapNotNull { id -> collections.firstOrNull { it.id == id } }
            ordered + collections.filter { it.id !in reordered.collectionIds }
        }
    }
    on<GiftCollectionsAction.Deleted> { deleted ->
        editingCollections(deleted.ownerId) { list ->
            list.filter {
                it.id !=
                    deleted.collectionId
            }
        }
    }
    on<GiftCollectionsAction.Replaced> { replaced ->
        editingCollections(replaced.ownerId) { list ->
            list.map {
                if (it.id ==
                    replaced.collection.id
                ) replaced.collection else it
            }
        }
    }

    on<UpdateActiveGiftAuctions> { update ->
        copy(
            giftAuctionStates = giftAuctionStates.puttingAll(update.states.associateBy { it.gift.id }),
            activeGiftAuctions = update.states,
        )
    }
}

private fun PaymentsState.editingCollections(
    ownerId: MessageSender,
    transform: (List<GiftCollection>) -> List<GiftCollection>,
): PaymentsState =
    copy(giftCollections = giftCollections.putting(ownerId, transform(giftCollections[ownerId].orEmpty())))
