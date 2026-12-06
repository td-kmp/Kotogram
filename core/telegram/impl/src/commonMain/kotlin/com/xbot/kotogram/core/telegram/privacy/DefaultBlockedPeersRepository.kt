package com.xbot.kotogram.core.telegram.privacy

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.BlockListsReducer
import com.xbot.kotogram.core.telegram.store.ListPage
import com.xbot.kotogram.core.telegram.store.PagedListLoader
import io.xbot.tdlib.api.BlockList
import io.xbot.tdlib.api.BlockMessageSenderFromReplies
import io.xbot.tdlib.api.GetBlockedMessageSenders
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderChat
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.SetMessageSenderBlockList
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow

// Adapted from TelegramCore's BlockedPeersContext and Telegram X's SettingsBlockedController.
internal class DefaultBlockedPeersRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : BlockedPeersRepository {
    private val blocked = PagedListLoader(
        store = store,
        lists = { it.peerLists.blockedMessageSenders },
        withLists = { state, lists -> state.copy(peerLists = state.peerLists.copy(blockedMessageSenders = lists)) },
        id = { it },
    ) { blockList, loaded ->
        client.request(GetBlockedMessageSenders(blockList = blockList, offset = loaded.size, limit = PAGE))
            .map { ListPage(it.senders, it.totalCount) }
    }

    override fun blockedMessageSenders(blockList: BlockList): Flow<PagedList<MessageSender>> = blocked.view(blockList)

    override suspend fun loadMoreBlockedMessageSenders(blockList: BlockList): Either<TelegramError, Boolean> =
        blocked.loadMore(blockList)

    override suspend fun setMessageSenderBlockList(
        senderId: MessageSender,
        blockList: BlockList?,
    ): Either<TelegramError, Unit> =
        client.request(SetMessageSenderBlockList(senderId = senderId, blockList = blockList)).map {
            // Workaround: TDLib reports a block only for a chat or a full info it has, the rest is applied here.
            val peers = store.state.value.peers
            val isReported = when (senderId) {
                is MessageSenderUser -> senderId.userId in peers.chats || senderId.userId in peers.userFullInfos
                is MessageSenderChat -> senderId.chatId in peers.chats
            }
            if (!isReported) store.update { BlockListsReducer.withSender(it, senderId, blockList) }
        }

    override suspend fun blockMessageSenderFromReplies(
        messageId: Long,
        deleteMessage: Boolean,
        deleteAllMessages: Boolean,
        reportSpam: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        BlockMessageSenderFromReplies(
            messageId = messageId,
            deleteMessage = deleteMessage,
            deleteAllMessages = deleteAllMessages,
            reportSpam = reportSpam,
        ),
    ).map { }

    private companion object {
        const val PAGE = 50
    }
}
