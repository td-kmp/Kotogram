package com.xbot.kotogram.core.telegram.messages

import kotlinx.serialization.Serializable

@Serializable
data class SecureStorages(
    val storages: Map<String, SecureStorage> = emptyMap(),
)
