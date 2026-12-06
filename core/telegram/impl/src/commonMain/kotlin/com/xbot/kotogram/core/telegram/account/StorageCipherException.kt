package com.xbot.kotogram.core.telegram.account

internal class StorageCipherException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
