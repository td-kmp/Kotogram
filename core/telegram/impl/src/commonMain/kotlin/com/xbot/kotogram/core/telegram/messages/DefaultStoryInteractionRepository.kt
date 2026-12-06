package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.appending
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.ChatStoryInteractionsKey
import com.xbot.kotogram.core.telegram.store.PageLoader
import com.xbot.kotogram.core.telegram.store.StoryInteractionsKey
import io.xbot.tdlib.api.GetChatStoryInteractions
import io.xbot.tdlib.api.GetStoryInteractions
import io.xbot.tdlib.api.ReactionType
import io.xbot.tdlib.api.StoryInteractions
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow

// Adapted from TelegramCore's EngineStoryViewListContext: viewers, reactions and reposts, page by page.
internal class DefaultStoryInteractionRepository(
    store: AccountStore,
    private val client: TdClient,
) : StoryInteractionRepository {
    private val own = PageLoader(
        store = store,
        pages = { it.storyInteractions.own },
        withPages = { state, pages -> state.copy(storyInteractions = state.storyInteractions.copy(own = pages)) },
        nextOffset = StoryInteractions::nextOffset,
        appending = StoryInteractions::appending,
    ) { key, offset ->
        val request = GetStoryInteractions(
            storyId = key.storyId,
            query = key.query,
            onlyContacts = key.onlyContacts,
            preferForwards = key.preferForwards,
            preferWithReaction = key.preferWithReaction,
            offset = offset,
            limit = PAGE,
        )
        client.request(request)
    }

    private val chats = PageLoader(
        store = store,
        pages = { it.storyInteractions.chats },
        withPages = { state, pages -> state.copy(storyInteractions = state.storyInteractions.copy(chats = pages)) },
        nextOffset = StoryInteractions::nextOffset,
        appending = StoryInteractions::appending,
    ) { key, offset ->
        val request = GetChatStoryInteractions(
            storyPosterChatId = key.storyPosterChatId,
            storyId = key.storyId,
            reactionType = key.reactionType,
            preferForwards = key.preferForwards,
            offset = offset,
            limit = PAGE,
        )
        client.request(request)
    }

    override fun storyInteractions(
        storyId: Int,
        query: String,
        onlyContacts: Boolean,
        preferForwards: Boolean,
        preferWithReaction: Boolean,
    ): Flow<StoryInteractions?> =
        own.view(StoryInteractionsKey(storyId, query, onlyContacts, preferForwards, preferWithReaction))

    override suspend fun loadMoreStoryInteractions(
        storyId: Int,
        query: String,
        onlyContacts: Boolean,
        preferForwards: Boolean,
        preferWithReaction: Boolean,
    ): Either<TelegramError, Boolean> =
        own.loadMore(StoryInteractionsKey(storyId, query, onlyContacts, preferForwards, preferWithReaction))

    override fun chatStoryInteractions(
        storyPosterChatId: Long,
        storyId: Int,
        reactionType: ReactionType?,
        preferForwards: Boolean,
    ): Flow<StoryInteractions?> =
        chats.view(ChatStoryInteractionsKey(storyPosterChatId, storyId, reactionType, preferForwards))

    override suspend fun loadMoreChatStoryInteractions(
        storyPosterChatId: Long,
        storyId: Int,
        reactionType: ReactionType?,
        preferForwards: Boolean,
    ): Either<TelegramError, Boolean> =
        chats.loadMore(ChatStoryInteractionsKey(storyPosterChatId, storyId, reactionType, preferForwards))

    private companion object {
        const val PAGE = 50
    }
}
