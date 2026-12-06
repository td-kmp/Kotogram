package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError
import kotlin.time.Duration

// Adapted from TelegramCore's RequestTwoStepPasswordResetResult.ErrorReason; the results are TDLib's ResetPasswordResult.
sealed interface RequestTwoStepPasswordResetError {
    data class LimitExceeded(
        val retryAfter: Duration,
    ) : RequestTwoStepPasswordResetError

    data class Generic(
        val error: TelegramError,
    ) : RequestTwoStepPasswordResetError
}
