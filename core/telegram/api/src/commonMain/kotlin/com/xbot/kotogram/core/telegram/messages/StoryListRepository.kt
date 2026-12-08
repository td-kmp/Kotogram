package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.LoadedList
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.ChatActiveStories
import io.xbot.tdlib.api.FoundStories
import io.xbot.tdlib.api.LocationAddress
import io.xbot.tdlib.api.Stories
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryAlbum
import io.xbot.tdlib.api.StoryList
import kotlinx.coroutines.flow.Flow

@Suppress("TooManyFunctions")
interface StoryListRepository {
    fun activeStories(storyList: StoryList): Flow<LoadedList<ChatActiveStories>>

    suspend fun loadMoreActiveStories(storyList: StoryList): Either<TelegramError, Boolean>

    suspend fun setChatActiveStoriesList(
        chatId: Long,
        storyList: StoryList,
    ): Either<TelegramError, Unit>

    fun chatActiveStories(chatId: Long): Flow<Loadable<ChatActiveStories>>

    fun chatPostedToChatPageStoriesContext(chatId: Long): PagedContext<Story, Stories>

    suspend fun setChatPinnedStories(
        chatId: Long,
        storyIds: List<Int>,
    ): Either<TelegramError, Unit>

    fun chatArchivedStoriesContext(chatId: Long): PagedContext<Story, Stories>

    fun chatStoryAlbums(chatId: Long): Flow<Loadable<List<StoryAlbum>>>

    fun storyAlbumStoriesContext(
        chatId: Long,
        storyAlbumId: Int,
    ): PagedContext<Story, Stories>

    suspend fun createStoryAlbum(
        storyPosterChatId: Long,
        name: String,
        storyIds: List<Int>,
    ): Either<TelegramError, StoryAlbum>

    suspend fun reorderStoryAlbums(
        chatId: Long,
        storyAlbumIds: List<Int>,
    ): Either<TelegramError, Unit>

    suspend fun deleteStoryAlbum(
        chatId: Long,
        storyAlbumId: Int,
    ): Either<TelegramError, Unit>

    suspend fun setStoryAlbumName(
        chatId: Long,
        storyAlbumId: Int,
        name: String,
    ): Either<TelegramError, StoryAlbum>

    suspend fun addStoryAlbumStories(
        chatId: Long,
        storyAlbumId: Int,
        storyIds: List<Int>,
    ): Either<TelegramError, StoryAlbum>

    suspend fun removeStoryAlbumStories(
        chatId: Long,
        storyAlbumId: Int,
        storyIds: List<Int>,
    ): Either<TelegramError, StoryAlbum>

    suspend fun reorderStoryAlbumStories(
        chatId: Long,
        storyAlbumId: Int,
        storyIds: List<Int>,
    ): Either<TelegramError, StoryAlbum>

    suspend fun searchPublicStoriesByTag(
        storyPosterChatId: Long,
        tag: String,
        offset: String,
        limit: Int,
    ): Either<TelegramError, FoundStories>

    suspend fun searchPublicStoriesByLocation(
        address: LocationAddress,
        offset: String,
        limit: Int,
    ): Either<TelegramError, FoundStories>

    suspend fun searchPublicStoriesByVenue(
        venueProvider: String,
        venueId: String,
        offset: String,
        limit: Int,
    ): Either<TelegramError, FoundStories>
}
