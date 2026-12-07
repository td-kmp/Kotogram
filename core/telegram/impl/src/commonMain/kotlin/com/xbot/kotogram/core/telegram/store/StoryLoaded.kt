package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Story

internal data class StoryLoaded(
    val story: Story,
) : AccountAction
