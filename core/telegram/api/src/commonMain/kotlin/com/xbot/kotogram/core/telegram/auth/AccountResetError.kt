package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.TelegramError
import kotlin.time.Duration

// Adapted from TelegramCore's AccountResetError; iOS's awaitingAccountReset state is a wait here, as TDLib keeps WaitPassword.
sealed interface AccountResetError {
    data object LimitExceeded : AccountResetError

    data class AwaitingReset(
        val protectedFor: Duration,
    ) : AccountResetError

    data class Generic(
        val error: TelegramError,
    ) : AccountResetError
}
