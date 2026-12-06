package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.EditMessageLiveLocation
import io.xbot.tdlib.api.LiveLocation
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's activeLiveLocationMessages and requestEditLiveLocation, over TDLib's active ones.
internal class DefaultLiveLocationRepository(
    store: AccountStore,
    instance: TdlibInstance,
    private val client: TdClient,
) : LiveLocationRepository {
    override val activeLiveLocationMessages: StateFlow<List<Message>> = store.state
        .map { it.activeLiveLocationMessages }
        .distinctUntilChanged { old, new -> old === new }
        .stateIn(instance.scope, SharingStarted.Eagerly, store.state.value.activeLiveLocationMessages)

    override suspend fun editMessageLiveLocation(
        chatId: Long,
        messageId: Long,
        location: LiveLocation?,
    ): Either<TelegramError, Message> =
        client.request(EditMessageLiveLocation(chatId = chatId, messageId = messageId, location = location))
}
