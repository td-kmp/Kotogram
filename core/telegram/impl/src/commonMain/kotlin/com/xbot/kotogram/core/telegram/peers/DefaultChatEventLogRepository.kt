package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.listContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.ChatEvent
import io.xbot.tdlib.api.ChatEventLogFilters
import io.xbot.tdlib.api.ChatEvents
import io.xbot.tdlib.api.GetChatEventLog
import io.xbot.tdlib.client.TdClient

// Adapted from TelegramCore's ChannelAdminEventLogContext, over TDLib's event log.
internal class DefaultChatEventLogRepository(
    private val store: AccountStore,
    private val instance: TdlibInstance,
    private val client: TdClient,
) : ChatEventLogRepository {
    override fun chatEventLogContext(
        chatId: Long,
        query: String,
        filters: ChatEventLogFilters?,
        userIds: List<Long>,
    ): PagedContext<ChatEvent, ChatEvents> = store.listContext(
        scope = instance.scope,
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
