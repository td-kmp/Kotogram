package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.listContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.ChatEvent
import io.xbot.tdlib.api.ChatEventLogFilters
import io.xbot.tdlib.api.ChatEvents
import io.xbot.tdlib.api.GetChatEventLog
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope

// Adapted from TelegramCore's ChannelAdminEventLogContext, over TDLib's event log.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultChatEventLogRepository(
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : ChatEventLogRepository {
    override fun chatEventLogContext(
        chatId: Long,
        query: String,
        filters: ChatEventLogFilters?,
        userIds: List<Long>,
    ): PagedContext<ChatEvent, ChatEvents> = store.listContext(
        scope = scope,
        load = { loaded ->
            client.request(GetChatEventLog(chatId, query, loaded.last?.id ?: 0L, PAGE, filters, userIds))
        },
        items = ChatEvents::events,
        identity = ChatEvent::id,
    )

    private companion object {
        const val PAGE = 50
    }
}
