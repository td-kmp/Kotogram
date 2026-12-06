package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError

// Adapted from TelegramCore's DeleteAccountError.
sealed interface DeleteAccountError {
    data class Generic(
        val error: TelegramError,
    ) : DeleteAccountError
}
