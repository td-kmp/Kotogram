package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError

// Adapted from TelegramCore's ReportMissingCodeError.
sealed interface ReportMissingCodeError {
    data class Generic(
        val error: TelegramError,
    ) : ReportMissingCodeError
}
