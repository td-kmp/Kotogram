package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateActiveEmojiReactions
import io.xbot.tdlib.api.UpdateAvailableMessageEffects
import io.xbot.tdlib.api.UpdateDefaultPaidReactionType
import io.xbot.tdlib.api.UpdateDefaultReactionType
import kotlinx.collections.immutable.toPersistentList

internal val ReactionsReducer = reducer(AccountState::reactions, { copy(reactions = it) }) {
    on<UpdateActiveEmojiReactions> { copy(activeEmojiReactions = it.emojis.toPersistentList()) }

    on<UpdateDefaultReactionType> { copy(defaultReactionType = it.reactionType) }

    on<UpdateAvailableMessageEffects> { copy(availableMessageEffects = it) }

    on<UpdateDefaultPaidReactionType> { copy(defaultPaidReactionType = it.type) }
}
