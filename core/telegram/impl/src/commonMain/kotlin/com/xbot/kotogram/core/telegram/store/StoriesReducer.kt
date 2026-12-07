package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.fullId
import com.xbot.kotogram.core.telegram.extensions.uploadProgress
import com.xbot.kotogram.core.telegram.extensions.uploadedFile
import com.xbot.kotogram.core.telegram.messages.PendingUpload
import com.xbot.kotogram.core.telegram.messages.StoryStealthMode
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryFullId
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateFile
import io.xbot.tdlib.api.UpdateStory
import io.xbot.tdlib.api.UpdateStoryDeleted
import io.xbot.tdlib.api.UpdateStoryPostFailed
import io.xbot.tdlib.api.UpdateStoryPostSucceeded
import io.xbot.tdlib.api.UpdateStoryStealthMode

// Adapted from TelegramCore's PendingStoryManager: TDLib sends a story being posted as an update before its upload.
internal object StoriesReducer : SliceReducer<StoriesState>(
    AccountState::stories,
    { state, stories -> state.copy(stories = stories) },
) {
    override fun reduce(
        slice: StoriesState,
        update: Update,
    ): StoriesState = when (update) {
        is UpdateStory -> slice.withStory(update.story)

        is UpdateStoryDeleted -> slice.without(StoryFullId(update.storyPosterChatId, update.storyId))

        is UpdateStoryPostSucceeded -> {
            slice.without(StoryFullId(update.story.posterChatId, update.oldStoryId)).withStory(update.story)
        }

        is UpdateStoryPostFailed -> slice.without(update.story.fullId)

        is UpdateStoryStealthMode -> slice.copy(
            stealthMode = StoryStealthMode(update.activeUntilDate, update.cooldownUntilDate),
        )

        is UpdateFile -> slice.withUpload(update)

        else -> slice
    }

    private fun StoriesState.withStory(story: Story): StoriesState {
        val file = story.content.uploadedFile()
        val uploads = if (story.isBeingPosted && file != null) {
            uploads.putting(story.fullId, PendingUpload(file.id, file.uploadProgress))
        } else {
            uploads.removing(story.fullId)
        }
        return copy(stories = stories.putting(story.fullId, story), uploads = uploads)
    }

    private fun StoriesState.without(key: StoryFullId) =
        copy(stories = stories.removing(key), uploads = uploads.removing(key))

    private fun StoriesState.withUpload(update: UpdateFile): StoriesState {
        if (uploads.isEmpty()) return this
        val progress = update.file.uploadProgress
        val changed = uploads.entries.fold(uploads) { all, entry ->
            if (entry.value.fileId == update.file.id && entry.value.progress != progress) {
                all.putting(entry.key, entry.value.copy(progress = progress))
            } else {
                all
            }
        }
        return if (changed === uploads) this else copy(uploads = changed)
    }
}
