package com.xbot.kotogram.core.telegram.privacy

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.cached
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.disconnectingAllWebsites
import com.xbot.kotogram.core.telegram.store.disconnectingWebsite
import com.xbot.kotogram.core.telegram.store.withWebsites
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.ConnectedWebsites
import io.xbot.tdlib.api.DisconnectAllWebsites
import io.xbot.tdlib.api.DisconnectWebsite
import io.xbot.tdlib.api.GetConnectedWebsites
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow

// Adapted from TelegramCore's WebSessionsContext.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultWebSessionsRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : WebSessionsRepository {
    override fun connectedWebsites(): Flow<Loadable<ConnectedWebsites>> = store.cached({
        it.privacy.websites
    }, asksAgain = true) {
        client.request(GetConnectedWebsites).onRight {
            store.update { state -> state.copy(privacy = state.privacy.withWebsites(it)) }
        }
    }

    override suspend fun disconnectWebsite(websiteId: Long): Either<TelegramError, Unit> =
        client.request(DisconnectWebsite(websiteId = websiteId)).map {
            store.update { state -> state.copy(privacy = state.privacy.disconnectingWebsite(websiteId)) }
        }

    override suspend fun disconnectAllWebsites(): Either<TelegramError, Unit> =
        client.request(DisconnectAllWebsites).map {
            store.update { state -> state.copy(privacy = state.privacy.disconnectingAllWebsites()) }
        }
}
