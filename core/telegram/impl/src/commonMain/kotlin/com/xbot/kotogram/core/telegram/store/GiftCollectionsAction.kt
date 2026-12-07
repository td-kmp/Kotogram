package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.GiftCollection
import io.xbot.tdlib.api.MessageSender

internal sealed interface GiftCollectionsAction : AccountAction {
    val ownerId: MessageSender

    data class Loaded(
        override val ownerId: MessageSender,
        val collections: List<GiftCollection>,
    ) : GiftCollectionsAction

    data class Created(
        override val ownerId: MessageSender,
        val collection: GiftCollection,
    ) : GiftCollectionsAction

    data class Reordered(
        override val ownerId: MessageSender,
        val collectionIds: List<Int>,
    ) : GiftCollectionsAction

    data class Deleted(
        override val ownerId: MessageSender,
        val collectionId: Int,
    ) : GiftCollectionsAction

    data class Replaced(
        override val ownerId: MessageSender,
        val collection: GiftCollection,
    ) : GiftCollectionsAction
}
