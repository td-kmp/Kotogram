package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError

// Adapted from TelegramCore's CancelTwoStepRecoveryEmailError.
sealed interface CancelTwoStepRecoveryEmailError {
    data class Generic(
        val error: TelegramError,
    ) : CancelTwoStepRecoveryEmailError
}
