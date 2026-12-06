package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError

// Adapted from TelegramCore's AuthorizationEmailVerificationError; TDLib has no timeouts.
sealed interface AuthorizationEmailVerificationError {
    data object LimitExceeded : AuthorizationEmailVerificationError

    data object CodeExpired : AuthorizationEmailVerificationError

    data object InvalidCode : AuthorizationEmailVerificationError

    data object InvalidEmailToken : AuthorizationEmailVerificationError

    data object EmailNotAllowed : AuthorizationEmailVerificationError

    data class Generic(
        val error: TelegramError,
    ) : AuthorizationEmailVerificationError
}
