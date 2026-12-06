package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError

// Adapted from TelegramCore's ExportAuthTransferTokenError.
sealed interface ExportAuthTransferTokenError {
    data object LimitExceeded : ExportAuthTransferTokenError

    data class Generic(
        val error: TelegramError,
    ) : ExportAuthTransferTokenError
}
