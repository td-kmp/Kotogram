package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.updatesOf
import com.xbot.kotogram.core.telegram.extensions.viewSource
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageTopic
import io.xbot.tdlib.api.UpdateNewMessage
import io.xbot.tdlib.api.ViewMessages
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

// Adapted from TelegramCore's AccountViewTracker history views and installInteractiveReadMessagesAction.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultMessageHistoryRepository(
    private val client: AccountClient,
    private val store: AccountClient.Store,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val opened: OpenedChats,
) : MessageHistoryRepository {
    override fun messageHistoryContext(
        chatId: Long,
        topicId: MessageTopic?,
        anchor: MessageHistoryAnchor,
        count: Int,
    ): MessageHistoryContext = DefaultMessageHistoryContext(
        store = store,
        client = client,
        parent = scope,
        opened = opened,
        source = MessageHistorySource(client, chatId, topicId),
        anchor = anchor,
        count = count,
    )

    override suspend fun installInteractiveReadMessagesAction(
        chatId: Long,
        topicId: MessageTopic?,
    ): Nothing = coroutineScope {
        val source = MessageHistorySource(client, chatId, topicId)
        val arrivals = Channel<Message>(Channel.UNLIMITED)
        launch(start = CoroutineStart.UNDISPATCHED) {
            client.updatesOf<UpdateNewMessage>().collect { arrivals.send(it.message) }
        }
        opened.whileOpen(chatId) {
            for (message in arrivals) {
                if (!message.isOutgoing && source.contains(message)) {
                    client.request(ViewMessages(chatId, [message.id], topicId.viewSource, forceRead = false))
                }
            }
        }
        awaitCancellation()
    }
}
