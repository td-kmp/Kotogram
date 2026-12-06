package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError

// Adapted from TelegramCore's AuthorizationPasswordVerificationError.
sealed interface AuthorizationPasswordVerificationError {
    data object LimitExceeded : AuthorizationPasswordVerificationError

    data object InvalidPassword : AuthorizationPasswordVerificationError

    data class Generic(
        val error: TelegramError,
    ) : AuthorizationPasswordVerificationError
}
