package com.xbot.kotogram.core.telegram

import kotlin.time.Duration

sealed interface TelegramError {
    data object Unauthorized : TelegramError

    data object NotFound : TelegramError

    // Adapted from TDLib's error docs: a 406 must not be processed or shown to the user.
    data object Silent : TelegramError

    data class TooManyRequests(
        val retryAfter: Duration,
    ) : TelegramError

    data class Request(
        val code: Int,
        val message: String,
    ) : TelegramError

    data class Unavailable(
        val reason: String,
    ) : TelegramError
}
