package com.xbot.kotogram.core.telegram.messages

import kotlinx.serialization.Serializable

@Serializable
data class BotBiometricsStates(
    val bots: Map<Long, BotBiometricsState> = emptyMap(),
)
