package com.xbot.kotogram.core.telegram.account

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.request
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.TdFunction
import io.xbot.tdlib.api.TdObject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class DefaultAppClient(
    private val context: SharedAccountContext,
) : AppClient {
    override suspend fun <R : TdObject> send(function: TdFunction<R>): Either<TelegramError, R> =
        context.active.mapNotNull { it.primary?.graph ?: it.currentAuth?.graph }.first().client.request(function)
}
