package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError

// Adapted from TelegramCore's AuthorizationCodeRequestError; TDLib has no timeouts.
sealed interface AuthorizationCodeRequestError {
    data object InvalidPhoneNumber : AuthorizationCodeRequestError

    data object LimitExceeded : AuthorizationCodeRequestError

    data object PhoneLimitExceeded : AuthorizationCodeRequestError

    data object PhoneBanned : AuthorizationCodeRequestError

    data object AppOutdated : AuthorizationCodeRequestError

    data class Generic(
        val error: TelegramError,
    ) : AuthorizationCodeRequestError
}
