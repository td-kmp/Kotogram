package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateActiveEmojiReactions
import io.xbot.tdlib.api.UpdateAvailableMessageEffects
import io.xbot.tdlib.api.UpdateDefaultPaidReactionType
import io.xbot.tdlib.api.UpdateDefaultReactionType
import kotlinx.collections.immutable.toPersistentList

internal object ReactionsReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        val reactions = state.reactions
        val reduced = when (update) {
            is UpdateActiveEmojiReactions -> reactions.copy(activeEmojiReactions = update.emojis.toPersistentList())
            is UpdateDefaultReactionType -> reactions.copy(defaultReactionType = update.reactionType)
            is UpdateAvailableMessageEffects -> reactions.copy(availableMessageEffects = update)
            is UpdateDefaultPaidReactionType -> reactions.copy(defaultPaidReactionType = update.type)
            else -> return state
        }
        return state.copy(reactions = reduced)
    }
}
