package com.xbot.kotogram.core.telegram.messages

data class StoryStealthMode(
    val activeUntilDate: Int = 0,
    val cooldownUntilDate: Int = 0,
)
