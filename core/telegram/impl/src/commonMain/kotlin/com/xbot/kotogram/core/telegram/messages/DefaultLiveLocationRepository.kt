package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.stateView
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.EditMessageLiveLocation
import io.xbot.tdlib.api.LiveLocation
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's activeLiveLocationMessages and requestEditLiveLocation, over TDLib's active ones.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultLiveLocationRepository(
    store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : LiveLocationRepository {
    override val activeLiveLocationMessages: StateFlow<List<Message>> =
        store.stateView(scope) { it.activeLiveLocationMessages }

    override suspend fun editMessageLiveLocation(
        chatId: Long,
        messageId: Long,
        location: LiveLocation?,
    ): Either<TelegramError, Message> =
        client.request(EditMessageLiveLocation(chatId = chatId, messageId = messageId, location = location))
}
