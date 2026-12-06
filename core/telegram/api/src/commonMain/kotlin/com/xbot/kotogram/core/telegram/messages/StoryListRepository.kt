package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.ChatActiveStories
import io.xbot.tdlib.api.FoundStories
import io.xbot.tdlib.api.LocationAddress
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryAlbum
import io.xbot.tdlib.api.StoryList
import kotlinx.coroutines.flow.Flow

@Suppress("TooManyFunctions")
interface StoryListRepository {
    fun activeStories(storyList: StoryList): Flow<PagedList<ChatActiveStories>>

    suspend fun loadMoreActiveStories(storyList: StoryList): Either<TelegramError, Boolean>

    suspend fun setChatActiveStoriesList(
        chatId: Long,
        storyList: StoryList,
    ): Either<TelegramError, Unit>

    fun chatActiveStories(chatId: Long): Flow<ChatActiveStories?>

    fun chatPostedToChatPageStories(chatId: Long): Flow<ChatPageStories>

    suspend fun loadMoreChatPostedToChatPageStories(chatId: Long): Either<TelegramError, Boolean>

    suspend fun setChatPinnedStories(
        chatId: Long,
        storyIds: List<Int>,
    ): Either<TelegramError, Unit>

    fun chatArchivedStories(chatId: Long): Flow<PagedList<Story>>

    suspend fun loadMoreChatArchivedStories(chatId: Long): Either<TelegramError, Boolean>

    fun chatStoryAlbums(chatId: Long): Flow<List<StoryAlbum>?>

    fun storyAlbumStories(
        chatId: Long,
        storyAlbumId: Int,
    ): Flow<PagedList<Story>>

    suspend fun loadMoreStoryAlbumStories(
        chatId: Long,
        storyAlbumId: Int,
    ): Either<TelegramError, Boolean>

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
