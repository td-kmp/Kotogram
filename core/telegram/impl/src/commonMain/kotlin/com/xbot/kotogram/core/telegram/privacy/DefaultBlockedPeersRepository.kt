package com.xbot.kotogram.core.telegram.privacy

import arrow.core.Either
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorInsertPosition.Head
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Inserted
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Removed
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.listContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.sender
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.BlockListChanged
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.BlockList
import io.xbot.tdlib.api.BlockMessageSenderFromReplies
import io.xbot.tdlib.api.GetBlockedMessageSenders
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderChat
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.MessageSenders
import io.xbot.tdlib.api.SetMessageSenderBlockList
import io.xbot.tdlib.api.UpdateChatBlockList
import io.xbot.tdlib.api.UpdateUserFullInfo
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope

// Adapted from TelegramCore's BlockedPeersContext and Telegram X's SettingsBlockedController.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultBlockedPeersRepository(
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : BlockedPeersRepository {
    override fun blockedMessageSendersContext(blockList: BlockList): PagedContext<MessageSender, MessageSenders> =
        store.listContext(
            scope = scope,
            load = { client.request(GetBlockedMessageSenders(blockList, offset = it.count, limit = PAGE)) },
            items = MessageSenders::senders,
            identity = { it },
            totalCount = MessageSenders::totalCount,
        ) {
            on<UpdateChatBlockList> { update ->
                val chat = before.peers.chats[update.chatId]
                chat?.sender()?.moving(blockList, was = chat.blockList, now = update.blockList)
            }
            on<UpdateUserFullInfo> { update ->
                val known = before.peers.userFullInfos[update.userId]?.takeIf { update.userId !in before.peers.chats }
                known?.let {
                    MessageSenderUser(update.userId).moving(blockList, it.blockList, update.userFullInfo.blockList)
                }
            }
            on<BlockListChanged> { if (it.blockList == blockList) Inserted(it.sender, Head) else Removed(it.sender) }
        }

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
            if (!isReported) store.dispatch(BlockListChanged(senderId, blockList))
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

    private fun MessageSender.moving(
        blockList: BlockList,
        was: BlockList?,
        now: BlockList?,
    ): CursorReactiveEvent<MessageSender, MessageSender>? = when {
        was == now -> null
        now == blockList -> Inserted(this, Head)
        was == blockList -> Removed(this)
        else -> null
    }

    private companion object {
        const val PAGE = 50
    }
}
