package com.xbot.kotogram.core.telegram.calls

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.offsetContext
import com.xbot.kotogram.core.telegram.extensions.reloadingCallMessages
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.MessageKey
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.CallDiscardReasonDeclined
import io.xbot.tdlib.api.CallDiscardReasonMissed
import io.xbot.tdlib.api.DeleteAllCallMessages
import io.xbot.tdlib.api.FoundMessages
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageCall
import io.xbot.tdlib.api.MessageGroupCall
import io.xbot.tdlib.api.SearchCallMessages
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateMessageContent
import io.xbot.tdlib.api.UpdateNewMessage
import io.xbot.tdlib.client.TdClient

// Adapted from TelegramCore's CallList: the call history as live pages, all calls or the missed ones.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultCallListRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : CallListRepository {
    override fun callMessagesContext(onlyMissed: Boolean): PagedContext<Message, FoundMessages> = store.offsetContext(
        key = onlyMissed,
        slots = { it.calls.callMessages },
        setSlots = { copy(calls = calls.copy(callMessages = it)) },
        load = { client.request(SearchCallMessages(offset = it, limit = PAGE, onlyMissed = onlyMissed)) },
        items = FoundMessages::messages,
        nextOffset = FoundMessages::nextOffset,
        identity = { MessageKey(it.chatId, it.id) },
        totalCount = FoundMessages::totalCount,
    )

    override suspend fun deleteAllCallMessages(revoke: Boolean): Either<TelegramError, Unit> =
        client.request(DeleteAllCallMessages(revoke = revoke)).map {
            store.update { it.copy(calls = it.calls.reloadingCallMessages()) }
        }

    private companion object {
        const val PAGE = 50
    }
}
