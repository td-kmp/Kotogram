package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.UpdateChatActiveStories

internal val ActiveStoriesReducer = reducer(AccountState::activeStories, { copy(activeStories = it) }) {
    on<UpdateChatActiveStories> {
        val stories = it.activeStories
        if (stories.stories.isEmpty()) removing(stories.chatId) else putting(stories.chatId, stories)
    }

    // Workaround: TDLib may answer getChatActiveStories without an update; an empty answer stays out, as an update's does.
    on<ActiveStoriesLoaded> {
        val stories = it.stories
        if (stories.stories.isEmpty() || stories.chatId in this) this else putting(stories.chatId, stories)
    }
}
