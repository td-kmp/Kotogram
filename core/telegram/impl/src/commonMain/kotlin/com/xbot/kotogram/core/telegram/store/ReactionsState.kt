package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.PaidReactionType
import io.xbot.tdlib.api.ReactionType
import io.xbot.tdlib.api.UpdateAvailableMessageEffects
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf

internal class ReactionsState(
    val activeEmojiReactions: PersistentList<String> = persistentListOf(),
    val defaultReactionType: ReactionType? = null,
    val availableMessageEffects: UpdateAvailableMessageEffects? = null,
    val defaultPaidReactionType: PaidReactionType? = null,
) {
    fun copy(
        activeEmojiReactions: PersistentList<String> = this.activeEmojiReactions,
        defaultReactionType: ReactionType? = this.defaultReactionType,
        availableMessageEffects: UpdateAvailableMessageEffects? = this.availableMessageEffects,
        defaultPaidReactionType: PaidReactionType? = this.defaultPaidReactionType,
    ) = ReactionsState(activeEmojiReactions, defaultReactionType, availableMessageEffects, defaultPaidReactionType)
}
