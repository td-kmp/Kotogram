package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateChatActiveStories

internal object ActiveStoriesReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        if (update !is UpdateChatActiveStories) return state
        val stories = update.activeStories
        val active = if (stories.stories.isEmpty()) {
            state.activeStories.removing(stories.chatId)
        } else {
            state.activeStories.putting(stories.chatId, stories)
        }
        return state.copy(activeStories = active)
    }
}
