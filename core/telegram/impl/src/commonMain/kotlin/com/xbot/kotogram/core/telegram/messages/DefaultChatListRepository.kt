package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.recover
import arrow.core.right
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.archiveSummary
import com.xbot.kotogram.core.telegram.extensions.chatListEntries
import com.xbot.kotogram.core.telegram.extensions.forumTopicEntries
import com.xbot.kotogram.core.telegram.extensions.hasSameRowsAs
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.ForumTopicsOffset
import com.xbot.kotogram.core.telegram.store.withForumTopicsPage
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AddChatToList
import io.xbot.tdlib.api.ChatList
import io.xbot.tdlib.api.ChatListArchive
import io.xbot.tdlib.api.GetForumTopics
import io.xbot.tdlib.api.LoadChats
import io.xbot.tdlib.api.ReadChatList
import io.xbot.tdlib.api.SetPinnedChats
import io.xbot.tdlib.api.ToggleChatIsMarkedAsUnread
import io.xbot.tdlib.api.ToggleChatIsPinned
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Adapted from TelegramCore's TelegramEngine.Messages.chatList and ChatListUI's .chatList and .forum locations.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultChatListRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : ChatListRepository {
    private val forumTopicPages = Mutex()

    // Adapted from ChatListUI's chatListViewForLocation: the head of the list, as many chats as the screen asks for.
    override fun chatList(
        list: ChatList,
        count: Int,
    ): Flow<List<ChatListEntry>> = store.state
        .distinctUntilChanged { old, new ->
            old.chatLists.orders[list] === new.chatLists.orders[list] && old.hasSameRowsAs(new)
        }
        .map { it.chatListEntries(list, count) }

    override suspend fun loadMore(list: ChatList): Either<TelegramError, Boolean> =
        client.request(LoadChats(chatList = list, limit = CHATS_PAGE)).map { true }.untilNotFound()

    override fun archive(): Flow<ArchiveSummary?> = store.state
        .distinctUntilChanged { old, new ->
            old.chatLists.orders[ChatListArchive] === new.chatLists.orders[ChatListArchive] &&
                old.peers.chats === new.peers.chats &&
                old.chatLists.unreadChatCounts === new.chatLists.unreadChatCounts &&
                old.chatLists.unreadMessageCounts === new.chatLists.unreadMessageCounts
        }
        .map { it.archiveSummary() }

    override fun forumTopicList(chatId: Long): Flow<List<ChatListEntry>> = store.state
        .distinctUntilChanged { old, new ->
            old.forumTopics[chatId] === new.forumTopics[chatId] &&
                old.hasSameRowsAs(new)
        }
        .map { it.forumTopicEntries(chatId) }

    override suspend fun loadMoreForumTopics(chatId: Long): Either<TelegramError, Boolean> = forumTopicPages.withLock {
        val list = store.state.value.forumTopics[chatId]
        val offset = if (list == null) ForumTopicsOffset.First else list.nextOffset ?: return@withLock false.right()
        val request = GetForumTopics(
            chatId = chatId,
            query = "",
            iconCustomEmojiId = 0L,
            excludeOpen = false,
            excludeClosed = false,
            offsetDate = offset.date,
            offsetMessageId = offset.messageId,
            offsetForumTopicId = offset.forumTopicId,
            limit = if (offset == ForumTopicsOffset.First) FIRST_TOPICS_PAGE else TOPICS_PAGE,
        )
        client.request(request).map { page ->
            store.update { it.copy(forumTopics = it.forumTopics.withForumTopicsPage(chatId, offset, page)) }
            page.topics.isNotEmpty()
        }
    }

    override fun chatListEntries(chatIds: List<Long>): Flow<List<ChatListEntry>> = store.state
        .distinctUntilChanged { old, new -> old.hasSameRowsAs(new) }
        .map { it.chatListEntries(chatIds) }

    override suspend fun markAllChatsAsRead(list: ChatList): Either<TelegramError, Unit> =
        client.request(ReadChatList(chatList = list)).map { }

    override suspend fun togglePeersUnreadMark(
        chatIds: List<Long>,
        isMarkedAsUnread: Boolean,
    ): Either<TelegramError, Unit> = either {
        for (chatId in chatIds) {
            client.request(ToggleChatIsMarkedAsUnread(chatId = chatId, isMarkedAsUnread = isMarkedAsUnread))
                .map { }
                .bind()
        }
    }

    override suspend fun toggleChatIsPinned(
        chatList: ChatList,
        chatId: Long,
        isPinned: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleChatIsPinned(chatList = chatList, chatId = chatId, isPinned = isPinned),
    ).map { }

    override suspend fun setPinnedChats(
        chatList: ChatList,
        chatIds: List<Long>,
    ): Either<TelegramError, Unit> = client.request(SetPinnedChats(chatList = chatList, chatIds = chatIds)).map { }

    override suspend fun addChatToList(
        chatId: Long,
        chatList: ChatList,
    ): Either<TelegramError, Unit> = client.request(AddChatToList(chatId = chatId, chatList = chatList)).map { }

    // Workaround: TDLib answers 404 once every chat or story of the list is loaded.
    private fun Either<TelegramError, Boolean>.untilNotFound(): Either<TelegramError, Boolean> =
        recover { error -> if (error is TelegramError.NotFound) false else raise(error) }

    private companion object {
        const val CHATS_PAGE = 30
        const val FIRST_TOPICS_PAGE = 20
        const val TOPICS_PAGE = 100
    }
}
