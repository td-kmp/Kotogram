package com.xbot.kotogram.core.telegram.messages

import kotlinx.serialization.Serializable

@Serializable
internal data class BotBiometricsStates(
    val bots: Map<Long, BotBiometricsState> = emptyMap(),
)
