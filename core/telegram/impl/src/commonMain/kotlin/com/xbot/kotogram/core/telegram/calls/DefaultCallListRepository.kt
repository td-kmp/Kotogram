package com.xbot.kotogram.core.telegram.calls

import arrow.core.Either
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorInsertPosition.Head
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Batch
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Inserted
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Invalidate
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Patched
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Removed
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.offsetContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.CallMessagesDeleted
import com.xbot.kotogram.core.telegram.store.MessageKey
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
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
import kotlinx.coroutines.CoroutineScope

// Adapted from TelegramCore's CallList: the call history as live pages, all calls or the missed ones.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultCallListRepository(
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : CallListRepository {
    override fun callMessagesContext(onlyMissed: Boolean): PagedContext<Message, FoundMessages> = store.offsetContext(
        scope = scope,
        load = { client.request(SearchCallMessages(offset = it, limit = PAGE, onlyMissed = onlyMissed)) },
        items = FoundMessages::messages,
        nextOffset = FoundMessages::nextOffset,
        identity = { MessageKey(it.chatId, it.id) },
        totalCount = FoundMessages::totalCount,
    ) {
        on<UpdateNewMessage> { update ->
            val message = update.message
            if (message.isCall() && (!onlyMissed || message.isMissedCall())) Inserted(message, Head) else null
        }
        on<UpdateMessageContent> { update ->
            Patched(MessageKey(update.chatId, update.messageId)) { it.copy(content = update.newContent) }
        }
        on<UpdateDeleteMessages> { update ->
            val removed = update.messageIds.map { MessageKey(update.chatId, it) }.filter { it in this }
            if (update.isPermanent && removed.isNotEmpty()) Batch(removed.map(::Removed)) else null
        }
        on<CallMessagesDeleted> { Invalidate }
    }

    override suspend fun deleteAllCallMessages(revoke: Boolean): Either<TelegramError, Unit> =
        client.request(DeleteAllCallMessages(revoke = revoke)).map { store.dispatch(CallMessagesDeleted) }

    private fun Message.isCall(): Boolean = content is MessageCall || content is MessageGroupCall

    // Copied from TDLib's get_message_content_index_mask: a missed call is incoming and missed or declined.
    private fun Message.isMissedCall(): Boolean = !isOutgoing && when (val content = content) {
        is MessageCall -> content.discardReason.let { it is CallDiscardReasonMissed || it is CallDiscardReasonDeclined }
        is MessageGroupCall -> content.wasMissed
        else -> false
    }

    private companion object {
        const val PAGE = 50
    }
}
