package com.xbot.kotogram.core.telegram.account

import io.xbot.tdlib.api.AccentColor

data class AccentColors(
    val colors: List<AccentColor>,
    val availableAccentColorIds: List<Int>,
)
