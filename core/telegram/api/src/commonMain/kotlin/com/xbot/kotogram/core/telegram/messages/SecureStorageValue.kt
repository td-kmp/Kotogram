package com.xbot.kotogram.core.telegram.messages

data class SecureStorageValue(
    val value: String?,
    val canRestore: Boolean,
)
