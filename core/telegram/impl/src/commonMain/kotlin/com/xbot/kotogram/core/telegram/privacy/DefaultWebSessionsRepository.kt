package com.xbot.kotogram.core.telegram.privacy

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.refreshedView
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.ConnectedWebsites
import io.xbot.tdlib.api.DisconnectAllWebsites
import io.xbot.tdlib.api.DisconnectWebsite
import io.xbot.tdlib.api.GetConnectedWebsites
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow

// Adapted from TelegramCore's WebSessionsContext.
internal class DefaultWebSessionsRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : WebSessionsRepository {
    override fun connectedWebsites(): Flow<ConnectedWebsites?> = store.refreshedView({ it.privacy.websites }) {
        client.request(GetConnectedWebsites).onRight { websites -> edit { websites } }
    }

    override suspend fun disconnectWebsite(websiteId: Long): Either<TelegramError, Unit> =
        client.request(DisconnectWebsite(websiteId = websiteId)).map {
            edit { it?.copy(websites = it.websites.filter { website -> website.id != websiteId }) }
        }

    override suspend fun disconnectAllWebsites(): Either<TelegramError, Unit> =
        client.request(DisconnectAllWebsites).map { edit { it?.copy(websites = []) } }

    private fun edit(transform: (ConnectedWebsites?) -> ConnectedWebsites?) =
        store.update { it.copy(privacy = it.privacy.copy(websites = transform(it.privacy.websites))) }
}
