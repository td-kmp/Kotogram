package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateActiveEmojiReactions
import io.xbot.tdlib.api.UpdateAvailableMessageEffects
import io.xbot.tdlib.api.UpdateDefaultPaidReactionType
import io.xbot.tdlib.api.UpdateDefaultReactionType
import kotlinx.collections.immutable.toPersistentList

internal fun AccountState.reduceReactions(update: Update): AccountState {
    val reduced = reactions.reduce(update)
    return if (reduced === reactions) this else copy(reactions = reduced)
}

private fun ReactionsState.reduce(update: Update): ReactionsState = when (update) {
    is UpdateActiveEmojiReactions -> update.let { copy(activeEmojiReactions = it.emojis.toPersistentList()) }
    is UpdateDefaultReactionType -> update.let { copy(defaultReactionType = it.reactionType) }
    is UpdateAvailableMessageEffects -> update.let { copy(availableMessageEffects = it) }
    is UpdateDefaultPaidReactionType -> update.let { copy(defaultPaidReactionType = it.type) }
    else -> this
}
