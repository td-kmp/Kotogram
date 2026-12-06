package com.xbot.kotogram.core.telegram.calls

data class GroupCallVerificationState(
    val generation: Int,
    val emojis: List<String>,
)
