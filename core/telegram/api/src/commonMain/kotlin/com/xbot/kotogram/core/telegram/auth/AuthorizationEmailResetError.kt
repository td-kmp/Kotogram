package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError

// Adapted from TelegramCore's AuthorizationEmailResetError.
sealed interface AuthorizationEmailResetError {
    data object LimitExceeded : AuthorizationEmailResetError

    data object CodeExpired : AuthorizationEmailResetError

    data object AlreadyInProgress : AuthorizationEmailResetError

    data class Generic(
        val error: TelegramError,
    ) : AuthorizationEmailResetError
}
