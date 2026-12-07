package com.xbot.kotogram.core.telegram.account

internal class StorageCipherException(
    message: String,
    cause: Throwable? = null,
    val isDataLost: Boolean = false,
) : Exception(message, cause)
