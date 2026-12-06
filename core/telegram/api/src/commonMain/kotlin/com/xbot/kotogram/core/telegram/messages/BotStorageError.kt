package com.xbot.kotogram.core.telegram.messages

sealed interface BotStorageError {
    data object Unsupported : BotStorageError

    data object QuotaExceeded : BotStorageError

    data object StorageNotEmpty : BotStorageError

    data object StorageNotFound : BotStorageError

    data object Unknown : BotStorageError
}
