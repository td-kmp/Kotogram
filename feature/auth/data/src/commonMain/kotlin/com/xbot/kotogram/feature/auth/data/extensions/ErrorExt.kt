package com.xbot.kotogram.feature.auth.data.extensions

import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.feature.auth.domain.model.AuthError

private val invalidCodeErrors: Set<String> = ["PHONE_CODE_INVALID", "PHONE_CODE_EMPTY"]

internal fun TelegramError.toAuthError(): AuthError = when (this) {
    is TelegramError.TooManyRequests -> AuthError.TooManyAttempts(retryAfter)

    is TelegramError.Request -> when {
        message == "PHONE_NUMBER_FLOOD" -> AuthError.TooManyAttempts(retryAfter = null)
        message == "PHONE_NUMBER_INVALID" -> AuthError.InvalidPhoneNumber
        message == "PHONE_NUMBER_BANNED" -> AuthError.PhoneNumberBanned
        message in invalidCodeErrors -> AuthError.InvalidCode
        message == "PHONE_CODE_EXPIRED" -> AuthError.CodeExpired
        message == "PASSWORD_HASH_INVALID" -> AuthError.InvalidPassword
        message.startsWith("EMAIL_") -> AuthError.InvalidEmail
        message.startsWith("FIRSTNAME_") || message.startsWith("LASTNAME_") -> AuthError.InvalidName
        else -> AuthError.Unknown(message)
    }

    else -> AuthError.Unknown(toString())
}
