package com.xbot.kotogram.core.telegram.messages

import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Patched
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.offsetContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.sender
import com.xbot.kotogram.core.telegram.extensions.uniqueId
import com.xbot.kotogram.core.telegram.paging.PagedContextEvents
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.BlockListChanged
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.BlockList
import io.xbot.tdlib.api.GetChatStoryInteractions
import io.xbot.tdlib.api.GetStoryInteractions
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.ReactionType
import io.xbot.tdlib.api.StoryInteraction
import io.xbot.tdlib.api.StoryInteractions
import io.xbot.tdlib.api.UpdateChatBlockList
import io.xbot.tdlib.api.UpdateUserFullInfo
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope

// Adapted from TelegramCore's EngineStoryViewListContext: viewers, reactions and reposts, page by page.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultStoryInteractionRepository(
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : StoryInteractionRepository {
    override fun storyInteractionsContext(
        storyId: Int,
        query: String,
        onlyContacts: Boolean,
        preferForwards: Boolean,
        preferWithReaction: Boolean,
    ): PagedContext<StoryInteraction, StoryInteractions> = store.offsetContext(
        scope = scope,
        load = { offset ->
            client.request(
                GetStoryInteractions(storyId, query, onlyContacts, preferForwards, preferWithReaction, offset, PAGE),
            )
        },
        items = StoryInteractions::interactions,
        nextOffset = StoryInteractions::nextOffset,
        identity = { it.uniqueId },
        totalCount = StoryInteractions::totalCount,
        events = { followingBlockLists() },
    )

    override fun chatStoryInteractionsContext(
        storyPosterChatId: Long,
        storyId: Int,
        reactionType: ReactionType?,
        preferForwards: Boolean,
    ): PagedContext<StoryInteraction, StoryInteractions> = store.offsetContext(
        scope = scope,
        load = { offset ->
            client.request(
                GetChatStoryInteractions(storyPosterChatId, storyId, reactionType, preferForwards, offset, PAGE),
            )
        },
        items = StoryInteractions::interactions,
        nextOffset = StoryInteractions::nextOffset,
        identity = { it.uniqueId },
        totalCount = StoryInteractions::totalCount,
        events = { followingBlockLists() },
    )

    // Adapted from TelegramCore's isBlockedFromStories on peers: a viewer shows the block list the sender has now.
    private fun PagedContextEvents<StoryInteraction, StoryInteractions, Any>.followingBlockLists() {
        on<UpdateChatBlockList> { update ->
            before.peers.chats[update.chatId]?.sender()?.let { blocking(it, update.blockList) }
        }
        on<UpdateUserFullInfo> { update ->
            if (update.userId in
                before.peers.chats
            ) null else blocking(MessageSenderUser(update.userId), update.userFullInfo.blockList)
        }
        on<BlockListChanged> { blocking(it.sender, it.blockList) }
    }

    private fun blocking(
        sender: MessageSender,
        blockList: BlockList?,
    ) = Patched<StoryInteraction, Any>(sender) { it.copy(blockList = blockList) }

    private companion object {
        const val PAGE = 50
    }
}
