package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError

// Adapted from TelegramCore's SignUpError.
sealed interface SignUpError {
    data object LimitExceeded : SignUpError

    data object CodeExpired : SignUpError

    data object InvalidFirstName : SignUpError

    data object InvalidLastName : SignUpError

    data class Generic(
        val error: TelegramError,
    ) : SignUpError
}
