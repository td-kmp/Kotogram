package com.xbot.kotogram.core.telegram.privacy

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.ConnectedWebsites
import kotlinx.coroutines.flow.Flow

interface WebSessionsRepository {
    fun connectedWebsites(): Flow<Loadable<ConnectedWebsites>>

    suspend fun disconnectWebsite(websiteId: Long): Either<TelegramError, Unit>

    suspend fun disconnectAllWebsites(): Either<TelegramError, Unit>
}
