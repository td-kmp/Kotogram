package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError

// Adapted from TelegramCore's RequestTwoStepVerificationPasswordRecoveryCodeError.
sealed interface RequestTwoStepVerificationPasswordRecoveryCodeError {
    data object LimitExceeded : RequestTwoStepVerificationPasswordRecoveryCodeError

    data class Generic(
        val error: TelegramError,
    ) : RequestTwoStepVerificationPasswordRecoveryCodeError
}
