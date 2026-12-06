package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.Error
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class ErrorExtTest {
    @Test
    fun tdlibErrorsBecomeTheirKinds() {
        assertEquals(TelegramError.Unauthorized, Error(401, "Unauthorized").toTelegramError())
        assertEquals(TelegramError.NotFound, Error(404, "Not Found").toTelegramError())
        assertEquals(TelegramError.Silent, Error(406, "").toTelegramError())
        assertEquals(
            TelegramError.Request(400, "PHONE_CODE_INVALID"),
            Error(400, "PHONE_CODE_INVALID").toTelegramError(),
        )
    }

    @Test
    fun aTooManyRequestsErrorCarriesItsWait() {
        assertEquals(
            TelegramError.TooManyRequests(10.seconds),
            Error(429, "Too Many Requests: retry after 10").toTelegramError(),
        )
        assertEquals(TelegramError.Request(429, "Too Many Requests"), Error(429, "Too Many Requests").toTelegramError())
    }
}
