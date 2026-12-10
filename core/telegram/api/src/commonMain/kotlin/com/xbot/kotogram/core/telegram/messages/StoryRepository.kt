package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.AvailableReactions
import io.xbot.tdlib.api.CanPostStoryResult
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.InputAudio
import io.xbot.tdlib.api.InputStoryAreas
import io.xbot.tdlib.api.InputStoryContent
import io.xbot.tdlib.api.ReactionType
import io.xbot.tdlib.api.ReportStoryResult
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryFullId
import io.xbot.tdlib.api.StoryPrivacySettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

@Suppress("TooManyFunctions")
interface StoryRepository {
    val stealthMode: StateFlow<StoryStealthMode>

    val storyUploadProgress: StateFlow<Map<StoryFullId, Float>>

    val storyPostResults: Flow<List<StoryPostResult>>

    fun acknowledgeStoryPostResult(result: StoryPostResult)

    fun story(
        storyPosterChatId: Long,
        storyId: Int,
    ): Flow<Loadable<Story>>

    suspend fun canPostStory(chatId: Long): Either<TelegramError, CanPostStoryResult>

    suspend fun getChatsToPostStories(): Either<TelegramError, List<Long>>

    @Suppress("LongParameterList")
    suspend fun postStory(
        chatId: Long,
        content: InputStoryContent,
        areas: InputStoryAreas?,
        caption: FormattedText?,
        music: InputAudio?,
        privacySettings: StoryPrivacySettings,
        albumIds: List<Int>,
        activePeriod: Int,
        fromStoryFullId: StoryFullId?,
        isPostedToChatPage: Boolean,
        protectContent: Boolean,
    ): Either<TelegramError, Story>

    suspend fun editStory(
        storyPosterChatId: Long,
        storyId: Int,
        content: InputStoryContent?,
        areas: InputStoryAreas?,
        caption: FormattedText?,
    ): Either<TelegramError, Unit>

    suspend fun editStoryCover(
        storyPosterChatId: Long,
        storyId: Int,
        coverFrameTimestamp: Double,
    ): Either<TelegramError, Unit>

    suspend fun editStoryMusic(
        storyPosterChatId: Long,
        storyId: Int,
        music: InputAudio?,
    ): Either<TelegramError, Unit>

    suspend fun setStoryPrivacySettings(
        storyId: Int,
        privacySettings: StoryPrivacySettings,
    ): Either<TelegramError, Unit>

    suspend fun toggleStoryIsPostedToChatPage(
        storyPosterChatId: Long,
        storyId: Int,
        isPostedToChatPage: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun deleteStory(
        storyPosterChatId: Long,
        storyId: Int,
    ): Either<TelegramError, Unit>

    suspend fun openStory(
        storyPosterChatId: Long,
        storyId: Int,
    ): Either<TelegramError, Unit>

    suspend fun closeStory(
        storyPosterChatId: Long,
        storyId: Int,
    ): Either<TelegramError, Unit>

    suspend fun getStoryAvailableReactions(rowSize: Int): Either<TelegramError, AvailableReactions>

    suspend fun setStoryReaction(
        storyPosterChatId: Long,
        storyId: Int,
        reactionType: ReactionType?,
        updateRecentReactions: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun reportStory(
        storyPosterChatId: Long,
        storyId: Int,
        optionId: ByteArray,
        text: String,
    ): Either<TelegramError, ReportStoryResult>

    suspend fun activateStoryStealthMode(): Either<TelegramError, Unit>
}
