package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.GiftCollection
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateActiveGiftAuctions
import io.xbot.tdlib.api.UpdateGiftAuctionState
import io.xbot.tdlib.api.UpdateOwnedStarCount

internal fun AccountState.reducePayments(action: Any): AccountState {
    val reduced = payments.reduce(action)
    return if (reduced === payments) this else copy(payments = reduced)
}

private fun PaymentsState.reduce(action: Any): PaymentsState = when (action) {
    is UpdateOwnedStarCount -> action.let { copy(ownedStarCount = it.starAmount) }

    is UpdateGiftAuctionState -> action.let { update ->
        copy(
            giftAuctionStates = giftAuctionStates.putting(update.state.gift.id, update.state),
        )
    }

    is PaymentsAction.GiftAuctionLoaded -> action.let {
        copy(giftAuctionStates = giftAuctionStates.putting(it.state.gift.id, it.state))
    }

    is PaymentsAction.AvailableGiftsLoaded -> action.let { copy(availableGifts = it.gifts) }

    is GiftCollectionsAction.Loaded -> action.let { editingCollections(it.ownerId) { _ -> it.collections } }

    is GiftCollectionsAction.Created -> action.let { created ->
        editingCollections(created.ownerId) {
            it +
                created.collection
        }
    }

    is GiftCollectionsAction.Reordered -> action.let { reordered ->
        editingCollections(reordered.ownerId) { collections ->
            val ordered = reordered.collectionIds.mapNotNull { id -> collections.firstOrNull { it.id == id } }
            ordered + collections.filter { it.id !in reordered.collectionIds }
        }
    }

    is GiftCollectionsAction.Deleted -> action.let { deleted ->
        editingCollections(deleted.ownerId) { list ->
            list.filter {
                it.id !=
                    deleted.collectionId
            }
        }
    }

    is GiftCollectionsAction.Replaced -> action.let { replaced ->
        editingCollections(replaced.ownerId) { list ->
            list.map {
                if (it.id ==
                    replaced.collection.id
                ) replaced.collection else it
            }
        }
    }

    is UpdateActiveGiftAuctions -> action.let { update ->
        copy(
            giftAuctionStates = giftAuctionStates.puttingAll(update.states.associateBy { it.gift.id }),
            activeGiftAuctions = update.states,
        )
    }

    else -> this
}

private fun PaymentsState.editingCollections(
    ownerId: MessageSender,
    transform: (List<GiftCollection>) -> List<GiftCollection>,
): PaymentsState =
    copy(giftCollections = giftCollections.putting(ownerId, transform(giftCollections[ownerId].orEmpty())))
