package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError

// Adapted from TelegramCore's PasswordRecoveryError.
sealed interface PasswordRecoveryError {
    data object InvalidCode : PasswordRecoveryError

    data object LimitExceeded : PasswordRecoveryError

    data object Expired : PasswordRecoveryError

    data class Generic(
        val error: TelegramError,
    ) : PasswordRecoveryError
}
