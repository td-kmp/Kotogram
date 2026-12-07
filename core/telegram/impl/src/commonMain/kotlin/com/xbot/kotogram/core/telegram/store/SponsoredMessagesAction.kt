package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.SponsoredMessages

internal sealed interface SponsoredMessagesAction : AccountAction {
    data class Loaded(
        val chatId: Long,
        val messages: SponsoredMessages,
    ) : SponsoredMessagesAction

    data class Reported(
        val chatId: Long,
        val messageId: Long,
    ) : SponsoredMessagesAction

    data object AdsHidden : SponsoredMessagesAction
}
