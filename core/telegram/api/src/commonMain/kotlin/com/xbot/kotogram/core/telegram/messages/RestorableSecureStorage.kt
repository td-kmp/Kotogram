package com.xbot.kotogram.core.telegram.messages

data class RestorableSecureStorage(
    val storageId: String,
    val accountName: String,
    val editedAt: Long,
)
