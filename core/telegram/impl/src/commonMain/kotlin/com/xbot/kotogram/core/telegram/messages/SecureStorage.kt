package com.xbot.kotogram.core.telegram.messages

import kotlinx.serialization.Serializable

@Serializable
data class SecureStorage(
    val userId: Long,
    val userName: String,
    val createdAt: Long,
    val editedAt: Long,
    val bots: Map<Long, Map<String, String>> = emptyMap(),
)
