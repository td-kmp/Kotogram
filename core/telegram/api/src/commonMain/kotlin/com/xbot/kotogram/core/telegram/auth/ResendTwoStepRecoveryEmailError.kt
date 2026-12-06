package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError

// Adapted from TelegramCore's ResendTwoStepRecoveryEmailError.
sealed interface ResendTwoStepRecoveryEmailError {
    data object Flood : ResendTwoStepRecoveryEmailError

    data class Generic(
        val error: TelegramError,
    ) : ResendTwoStepRecoveryEmailError
}
