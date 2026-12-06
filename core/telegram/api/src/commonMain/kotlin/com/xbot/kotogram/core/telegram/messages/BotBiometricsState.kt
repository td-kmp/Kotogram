package com.xbot.kotogram.core.telegram.messages

import kotlinx.serialization.Serializable

@Serializable
data class BotBiometricsState(
    val deviceId: String,
    val accessRequested: Boolean = false,
    val accessGranted: Boolean = false,
    val token: String? = null,
)
