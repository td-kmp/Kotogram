package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError

// Adapted from TelegramCore's AuthorizationSendEmailCodeError; TDLib has no timeouts.
sealed interface AuthorizationSendEmailCodeError {
    data object LimitExceeded : AuthorizationSendEmailCodeError

    data object CodeExpired : AuthorizationSendEmailCodeError

    data object InvalidEmail : AuthorizationSendEmailCodeError

    data object EmailNotAllowed : AuthorizationSendEmailCodeError

    data class Generic(
        val error: TelegramError,
    ) : AuthorizationSendEmailCodeError
}
