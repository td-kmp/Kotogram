package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.offsetContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.uniqueId
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.ChatStoryInteractionsKey
import com.xbot.kotogram.core.telegram.store.StoryInteractionsKey
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.GetChatStoryInteractions
import io.xbot.tdlib.api.GetStoryInteractions
import io.xbot.tdlib.api.ReactionType
import io.xbot.tdlib.api.StoryInteraction
import io.xbot.tdlib.api.StoryInteractions
import io.xbot.tdlib.client.TdClient

// Adapted from TelegramCore's EngineStoryViewListContext: viewers, reactions and reposts, page by page.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultStoryInteractionRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : StoryInteractionRepository {
    override fun storyInteractionsContext(
        storyId: Int,
        query: String,
        onlyContacts: Boolean,
        preferForwards: Boolean,
        preferWithReaction: Boolean,
    ): PagedContext<StoryInteraction, StoryInteractions> = store.offsetContext(
        key = StoryInteractionsKey(storyId, query, onlyContacts, preferForwards, preferWithReaction),
        slots = { it.stories.interactions },
        setSlots = { copy(stories = stories.copy(interactions = it)) },
        load = { offset ->
            client.request(
                GetStoryInteractions(storyId, query, onlyContacts, preferForwards, preferWithReaction, offset, PAGE),
            )
        },
        items = StoryInteractions::interactions,
        nextOffset = StoryInteractions::nextOffset,
        identity = { it.uniqueId },
        totalCount = StoryInteractions::totalCount,
    )

    override fun chatStoryInteractionsContext(
        storyPosterChatId: Long,
        storyId: Int,
        reactionType: ReactionType?,
        preferForwards: Boolean,
    ): PagedContext<StoryInteraction, StoryInteractions> = store.offsetContext(
        key = ChatStoryInteractionsKey(storyPosterChatId, storyId, reactionType, preferForwards),
        slots = { it.stories.chatInteractions },
        setSlots = { copy(stories = stories.copy(chatInteractions = it)) },
        load = { offset ->
            client.request(
                GetChatStoryInteractions(storyPosterChatId, storyId, reactionType, preferForwards, offset, PAGE),
            )
        },
        items = StoryInteractions::interactions,
        nextOffset = StoryInteractions::nextOffset,
        identity = { it.uniqueId },
        totalCount = StoryInteractions::totalCount,
    )

    private companion object {
        const val PAGE = 50
    }
}
