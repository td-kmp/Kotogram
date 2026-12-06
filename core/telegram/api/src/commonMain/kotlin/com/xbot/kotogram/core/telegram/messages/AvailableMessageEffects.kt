package com.xbot.kotogram.core.telegram.messages

data class AvailableMessageEffects(
    val reactionEffectIds: List<Long>,
    val stickerEffectIds: List<Long>,
)
