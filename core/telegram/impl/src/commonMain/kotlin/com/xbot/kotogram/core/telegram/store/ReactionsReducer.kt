package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateActiveEmojiReactions
import io.xbot.tdlib.api.UpdateAvailableMessageEffects
import io.xbot.tdlib.api.UpdateDefaultPaidReactionType
import io.xbot.tdlib.api.UpdateDefaultReactionType
import kotlinx.collections.immutable.toPersistentList

internal object ReactionsReducer : SliceReducer<ReactionsState>(
    AccountState::reactions,
    { state, reactions -> state.copy(reactions = reactions) },
) {
    override fun reduce(
        slice: ReactionsState,
        update: Update,
    ): ReactionsState = when (update) {
        is UpdateActiveEmojiReactions -> slice.copy(activeEmojiReactions = update.emojis.toPersistentList())
        is UpdateDefaultReactionType -> slice.copy(defaultReactionType = update.reactionType)
        is UpdateAvailableMessageEffects -> slice.copy(availableMessageEffects = update)
        is UpdateDefaultPaidReactionType -> slice.copy(defaultPaidReactionType = update.type)
        else -> slice
    }
}
