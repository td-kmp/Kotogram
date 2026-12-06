package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError

// Adapted from TelegramCore's ConfirmTwoStepRecoveryEmailError.
sealed interface ConfirmTwoStepRecoveryEmailError {
    data object InvalidEmail : ConfirmTwoStepRecoveryEmailError

    data object InvalidCode : ConfirmTwoStepRecoveryEmailError

    data object Flood : ConfirmTwoStepRecoveryEmailError

    data object Expired : ConfirmTwoStepRecoveryEmailError

    data class Generic(
        val error: TelegramError,
    ) : ConfirmTwoStepRecoveryEmailError
}
