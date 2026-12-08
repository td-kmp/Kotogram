package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateActiveEmojiReactions
import io.xbot.tdlib.api.UpdateAvailableMessageEffects
import io.xbot.tdlib.api.UpdateDefaultPaidReactionType
import io.xbot.tdlib.api.UpdateDefaultReactionType
import kotlinx.collections.immutable.toPersistentList

internal fun AccountState.reduceReactions(action: Any): AccountState {
    val reduced = reactions.reduce(action)
    return if (reduced === reactions) this else copy(reactions = reduced)
}

private fun ReactionsState.reduce(action: Any): ReactionsState = when (action) {
    is UpdateActiveEmojiReactions -> action.let { copy(activeEmojiReactions = it.emojis.toPersistentList()) }
    is UpdateDefaultReactionType -> action.let { copy(defaultReactionType = it.reactionType) }
    is UpdateAvailableMessageEffects -> action.let { copy(availableMessageEffects = it) }
    is UpdateDefaultPaidReactionType -> action.let { copy(defaultPaidReactionType = it.type) }
    else -> this
}
