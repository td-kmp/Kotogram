package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.SponsoredMessages
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal fun AccountState.reduceSponsoredMessages(action: Any): AccountState {
    val reduced = sponsoredMessages.reduce(action)
    return if (reduced === sponsoredMessages) this else copy(sponsoredMessages = reduced)
}

private fun PersistentMap<Long, SponsoredMessages>.reduce(action: Any): PersistentMap<Long, SponsoredMessages> =
    when (action) {
        is SponsoredMessagesAction.Loaded -> action.let { putting(it.chatId, it.messages) }

        is SponsoredMessagesAction.Reported -> action.let { reported ->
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

        is SponsoredMessagesAction.AdsHidden -> action.let { persistentMapOf() }

        else -> this
    }
