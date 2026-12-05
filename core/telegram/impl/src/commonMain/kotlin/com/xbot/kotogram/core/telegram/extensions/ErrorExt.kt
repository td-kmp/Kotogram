package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.Error
import kotlin.time.Duration.Companion.seconds

internal fun Error.toTelegramError(): TelegramError {
    val retryAfter = if (code == TOO_MANY_REQUESTS) message.removePrefix(RETRY_AFTER).toIntOrNull() else null
    return when {
        code == UNAUTHORIZED -> TelegramError.Unauthorized
        code == NOT_FOUND -> TelegramError.NotFound
        code == SILENT -> TelegramError.Silent
        retryAfter != null && retryAfter > 0 -> TelegramError.TooManyRequests(retryAfter.seconds)
        else -> TelegramError.Request(code, message)
    }
}

private const val UNAUTHORIZED = 401
private const val NOT_FOUND = 404
private const val SILENT = 406
private const val TOO_MANY_REQUESTS = 429

// Copied from TDLib's Global::get_retry_after, the only format TDLib gives a wait in.
private const val RETRY_AFTER = "Too Many Requests: retry after "
