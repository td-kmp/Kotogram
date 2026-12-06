package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError

// Adapted from TelegramCore's UpdateTwoStepVerificationPasswordError.
sealed interface UpdateTwoStepVerificationPasswordError {
    data object InvalidEmail : UpdateTwoStepVerificationPasswordError

    data class Generic(
        val error: TelegramError,
    ) : UpdateTwoStepVerificationPasswordError
}
