package com.xbot.kotogram.core.telegram.account

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.request
import io.xbot.tdlib.api.TdFunction
import io.xbot.tdlib.api.TdObject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull

internal class DefaultAppClient(
    private val context: SharedAccountContext,
) : AppClient {
    override suspend fun <R : TdObject> send(function: TdFunction<R>): Either<TelegramError, R> =
        context.active.mapNotNull { it.primary?.instance ?: it.currentAuth?.instance }.first().client.request(function)
}
