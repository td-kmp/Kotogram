package com.xbot.kotogram.core.telegram.account

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.TdFunction
import io.xbot.tdlib.api.TdObject

interface AppClient {
    suspend fun <R : TdObject> send(function: TdFunction<R>): Either<TelegramError, R>
}
