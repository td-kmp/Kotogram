package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.askedView
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.toTelegramError
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.StoryLoaded
import com.xbot.kotogram.core.telegram.store.bufferedEvents
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.ActivateStoryStealthMode
import io.xbot.tdlib.api.AvailableReactions
import io.xbot.tdlib.api.CanPostStory
import io.xbot.tdlib.api.CanPostStoryResult
import io.xbot.tdlib.api.CloseStory
import io.xbot.tdlib.api.DeleteStory
import io.xbot.tdlib.api.EditStory
import io.xbot.tdlib.api.EditStoryCover
import io.xbot.tdlib.api.EditStoryMusic
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GetChatsToPostStories
import io.xbot.tdlib.api.GetStory
import io.xbot.tdlib.api.GetStoryAvailableReactions
import io.xbot.tdlib.api.InputAudio
import io.xbot.tdlib.api.InputStoryAreas
import io.xbot.tdlib.api.InputStoryContent
import io.xbot.tdlib.api.OpenStory
import io.xbot.tdlib.api.PostStory
import io.xbot.tdlib.api.ReactionType
import io.xbot.tdlib.api.ReportStory
import io.xbot.tdlib.api.ReportStoryResult
import io.xbot.tdlib.api.SetStoryPrivacySettings
import io.xbot.tdlib.api.SetStoryReaction
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryFullId
import io.xbot.tdlib.api.StoryPrivacySettings
import io.xbot.tdlib.api.ToggleStoryIsPostedToChatPage
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateStoryPostFailed
import io.xbot.tdlib.api.UpdateStoryPostSucceeded
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's stories in TelegramEngine.Messages and PendingStoryManager, over TDLib's stories.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class, binding = binding<StoryRepository>())
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
internal class DefaultStoryRepository(
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : StoryRepository,
    ManagedOperation {
    private val events = bufferedEvents<Update, StoryPostResult> { update ->
        when (update) {
            is UpdateStoryPostSucceeded -> StoryPostResult.Succeeded(update.story, update.oldStoryId)

            is UpdateStoryPostFailed -> StoryPostResult.Failed(
                update.story,
                update.error.toTelegramError(),
                update.errorType,
            )

            else -> null
        }
    }

    override val stealthMode: StateFlow<StoryStealthMode> = store.state
        .map { it.stories.stealthMode }
        .distinctUntilChanged()
        .stateIn(scope, SharingStarted.Eagerly, store.state.value.stories.stealthMode)

    override val storyUploadProgress: StateFlow<Map<StoryFullId, Float>> = store.state
        .map { it.stories.uploads }
        .distinctUntilChanged { old, new -> old === new }
        .map { uploads -> uploads.mapValues { it.value.progress } }
        .stateIn(
            scope,
            SharingStarted.Eagerly,
            store.state.value.stories.uploads.mapValues {
                it.value.progress
            },
        )

    override val storyPostResults: Flow<StoryPostResult> = events.events

    override fun story(
        storyPosterChatId: Long,
        storyId: Int,
    ): Flow<Story?> {
        val key = StoryFullId(posterChatId = storyPosterChatId, storyId = storyId)
        // Workaround: TDLib answers getStory without an update, so the answer is kept unless an update came first.
        return store.askedView({ it.stories.stories[key] }) {
            client.request(GetStory(storyPosterChatId = storyPosterChatId, storyId = storyId)).onRight { story ->
                store.dispatch(StoryLoaded(story))
            }
        }
    }

    override suspend fun canPostStory(chatId: Long): Either<TelegramError, CanPostStoryResult> =
        client.request(CanPostStory(chatId = chatId))

    override suspend fun getChatsToPostStories(): Either<TelegramError, List<Long>> =
        client.request(GetChatsToPostStories).map { it.chatIds }

    override suspend fun postStory(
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
    ): Either<TelegramError, Story> = client.request(
        PostStory(
            chatId = chatId,
            content = content,
            areas = areas,
            caption = caption,
            music = music,
            privacySettings = privacySettings,
            albumIds = albumIds,
            activePeriod = activePeriod,
            fromStoryFullId = fromStoryFullId,
            isPostedToChatPage = isPostedToChatPage,
            protectContent = protectContent,
        ),
    )

    override suspend fun editStory(
        storyPosterChatId: Long,
        storyId: Int,
        content: InputStoryContent?,
        areas: InputStoryAreas?,
        caption: FormattedText?,
    ): Either<TelegramError, Unit> = client.request(
        EditStory(
            storyPosterChatId = storyPosterChatId,
            storyId = storyId,
            content = content,
            areas = areas,
            caption = caption,
        ),
    ).map { }

    override suspend fun editStoryCover(
        storyPosterChatId: Long,
        storyId: Int,
        coverFrameTimestamp: Double,
    ): Either<TelegramError, Unit> = client.request(
        EditStoryCover(
            storyPosterChatId = storyPosterChatId,
            storyId = storyId,
            coverFrameTimestamp = coverFrameTimestamp,
        ),
    ).map { }

    override suspend fun editStoryMusic(
        storyPosterChatId: Long,
        storyId: Int,
        music: InputAudio?,
    ): Either<TelegramError, Unit> = client.request(
        EditStoryMusic(storyPosterChatId = storyPosterChatId, storyId = storyId, music = music),
    ).map { }

    override suspend fun setStoryPrivacySettings(
        storyId: Int,
        privacySettings: StoryPrivacySettings,
    ): Either<TelegramError, Unit> =
        client.request(SetStoryPrivacySettings(storyId = storyId, privacySettings = privacySettings)).map { }

    override suspend fun toggleStoryIsPostedToChatPage(
        storyPosterChatId: Long,
        storyId: Int,
        isPostedToChatPage: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleStoryIsPostedToChatPage(
            storyPosterChatId = storyPosterChatId,
            storyId = storyId,
            isPostedToChatPage = isPostedToChatPage,
        ),
    ).map { }

    override suspend fun deleteStory(
        storyPosterChatId: Long,
        storyId: Int,
    ): Either<TelegramError, Unit> =
        client.request(DeleteStory(storyPosterChatId = storyPosterChatId, storyId = storyId)).map { }

    override suspend fun openStory(
        storyPosterChatId: Long,
        storyId: Int,
    ): Either<TelegramError, Unit> =
        client.request(OpenStory(storyPosterChatId = storyPosterChatId, storyId = storyId)).map { }

    override suspend fun closeStory(
        storyPosterChatId: Long,
        storyId: Int,
    ): Either<TelegramError, Unit> =
        client.request(CloseStory(storyPosterChatId = storyPosterChatId, storyId = storyId)).map { }

    override suspend fun getStoryAvailableReactions(rowSize: Int): Either<TelegramError, AvailableReactions> =
        client.request(GetStoryAvailableReactions(rowSize = rowSize))

    override suspend fun setStoryReaction(
        storyPosterChatId: Long,
        storyId: Int,
        reactionType: ReactionType?,
        updateRecentReactions: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        SetStoryReaction(
            storyPosterChatId = storyPosterChatId,
            storyId = storyId,
            reactionType = reactionType,
            updateRecentReactions = updateRecentReactions,
        ),
    ).map { }

    override suspend fun reportStory(
        storyPosterChatId: Long,
        storyId: Int,
        optionId: ByteArray,
        text: String,
    ): Either<TelegramError, ReportStoryResult> = client.request(
        ReportStory(storyPosterChatId = storyPosterChatId, storyId = storyId, optionId = optionId, text = text),
    )

    override suspend fun activateStoryStealthMode(): Either<TelegramError, Unit> =
        client.request(ActivateStoryStealthMode).map { }

    override fun start() = events.follow(store, scope)
}
