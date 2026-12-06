package com.xbot.kotogram.core.telegram.store

internal data class StoryInteractionsKey(
    val storyId: Int,
    val query: String,
    val onlyContacts: Boolean,
    val preferForwards: Boolean,
    val preferWithReaction: Boolean,
)
