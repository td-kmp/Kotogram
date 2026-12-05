package com.xbot.kotogram.feature.auth.data.extensions

import arrow.core.Either
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.feature.auth.domain.model.AuthError
import io.xbot.tdlib.api.TdFunction
import io.xbot.tdlib.api.TdObject
import io.xbot.tdlib.client.TdClient

internal suspend fun <R : TdObject> TdClient.authRequest(function: TdFunction<R>): Either<AuthError, R> =
    request(function).mapLeft { it.toAuthError() }
