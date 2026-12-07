package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.ReceivedGift

internal sealed interface GiftsAction : AccountAction {
    data class OwnerChanged(
        val ownerId: MessageSender,
        val collectionId: Int? = null,
    ) : GiftsAction

    data class Pinned(
        val ownerId: MessageSender,
        val receivedGiftIds: List<String>,
    ) : GiftsAction

    data class SavedChanged(
        val receivedGiftId: String,
        val isSaved: Boolean,
    ) : GiftsAction

    data class Gone(
        val receivedGiftIds: Collection<String>,
    ) : GiftsAction

    data class Replaced(
        val receivedGiftId: String,
        val gift: ReceivedGift,
    ) : GiftsAction

    data class NotificationsToggled(
        val chatId: Long,
        val areEnabled: Boolean,
    ) : GiftsAction

    data class ResaleBought(
        val giftName: String,
    ) : GiftsAction
}
