package com.xbot.kotogram.core.telegram.privacy

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.blockingInteractions
import com.xbot.kotogram.core.telegram.extensions.blockingSender
import com.xbot.kotogram.core.telegram.extensions.listContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.sender
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesBinding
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
import io.xbot.tdlib.client.TdClient

// Adapted from TelegramCore's BlockedPeersContext and Telegram X's SettingsBlockedController.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultBlockedPeersRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : BlockedPeersRepository {
    override fun blockedMessageSendersContext(blockList: BlockList): PagedContext<MessageSender, MessageSenders> =
        store.listContext(
            key = blockList,
            slots = { it.peers.blockedSenders },
            setSlots = { copy(peers = peers.copy(blockedSenders = it)) },
            load = { client.request(GetBlockedMessageSenders(blockList, offset = it.list.items.size, limit = PAGE)) },
            items = MessageSenders::senders,
            identity = { it },
            totalCount = MessageSenders::totalCount,
        )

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
            if (!isReported) {
                store.update {
                    it.copy(
                        peers = it.peers.blockingSender(senderId, blockList),
                        stories = it.stories.blockingInteractions(senderId, blockList),
                    )
                }
            }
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
