package com.xbot.kotogram.core.telegram.extensions

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.TdLibUnavailableException
import io.xbot.tdlib.api.TdFunction
import io.xbot.tdlib.api.TdObject
import io.xbot.tdlib.client.TdClient
import io.xbot.tdlib.client.TdException
import kotlinx.serialization.SerializationException

suspend fun <R : TdObject> TdClient.request(function: TdFunction<R>): Either<TelegramError, R> = try {
    send(function).right()
} catch (e: TdException) {
    e.error.toTelegramError().left()
} catch (e: TdLibUnavailableException) {
    TelegramError.Unavailable(e.message.orEmpty()).left()
} catch (e: SerializationException) {
    TelegramError.Unavailable("TDLib's answer can't be decoded: ${e.message}").left()
}
