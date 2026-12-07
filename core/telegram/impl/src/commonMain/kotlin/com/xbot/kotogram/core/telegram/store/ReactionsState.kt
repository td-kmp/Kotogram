package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.PaidReactionType
import io.xbot.tdlib.api.ReactionType
import io.xbot.tdlib.api.UpdateAvailableMessageEffects
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf

internal data class ReactionsState(
    val activeEmojiReactions: PersistentList<String> = persistentListOf(),
    val defaultReactionType: ReactionType? = null,
    val availableMessageEffects: UpdateAvailableMessageEffects? = null,
    val defaultPaidReactionType: PaidReactionType? = null,
) : StoreState()
