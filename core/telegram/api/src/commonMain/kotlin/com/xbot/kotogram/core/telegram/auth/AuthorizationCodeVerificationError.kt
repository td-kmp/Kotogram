package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError

// Adapted from TelegramCore's AuthorizationCodeVerificationError.
sealed interface AuthorizationCodeVerificationError {
    data object InvalidCode : AuthorizationCodeVerificationError

    data object LimitExceeded : AuthorizationCodeVerificationError

    data object CodeExpired : AuthorizationCodeVerificationError

    data object InvalidEmailToken : AuthorizationCodeVerificationError

    data object InvalidEmailAddress : AuthorizationCodeVerificationError

    data class Generic(
        val error: TelegramError,
    ) : AuthorizationCodeVerificationError
}
