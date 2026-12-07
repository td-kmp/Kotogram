package com.xbot.kotogram.core.telegram.store

import kotlinx.collections.immutable.persistentMapOf

internal val SponsoredMessagesReducer = reducer(AccountState::sponsoredMessages, { copy(sponsoredMessages = it) }) {
    on<SponsoredMessagesAction.Loaded> { putting(it.chatId, it.messages) }
    on<SponsoredMessagesAction.Reported> { reported ->
        val found = this[reported.chatId]
        if (found ==
            null
        ) this else putting(
            reported.chatId,
            found.copy(
                messages = found.messages.filter {
                    it.messageId !=
                        reported.messageId
                },
            ),
        )
    }
    on<SponsoredMessagesAction.AdsHidden> { persistentMapOf() }
}
