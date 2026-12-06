package com.xbot.kotogram.core.telegram.account

import io.xbot.tdlib.api.ProfileAccentColor

data class ProfileAccentColors(
    val colors: List<ProfileAccentColor>,
    val availableAccentColorIds: List<Int>,
)
