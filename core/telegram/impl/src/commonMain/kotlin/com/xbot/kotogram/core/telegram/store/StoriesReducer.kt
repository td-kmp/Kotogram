package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.blockingInteractions
import com.xbot.kotogram.core.telegram.extensions.fullId
import com.xbot.kotogram.core.telegram.extensions.sender
import com.xbot.kotogram.core.telegram.extensions.uploadProgress
import com.xbot.kotogram.core.telegram.extensions.uploadedFile
import com.xbot.kotogram.core.telegram.messages.PendingUpload
import com.xbot.kotogram.core.telegram.messages.StoryStealthMode
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryFullId
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateChatBlockList
import io.xbot.tdlib.api.UpdateFile
import io.xbot.tdlib.api.UpdateStory
import io.xbot.tdlib.api.UpdateStoryDeleted
import io.xbot.tdlib.api.UpdateStoryPostFailed
import io.xbot.tdlib.api.UpdateStoryPostSucceeded
import io.xbot.tdlib.api.UpdateStoryStealthMode
import io.xbot.tdlib.api.UpdateUserFullInfo

// Adapted from TelegramCore's PendingStoryManager: TDLib sends a story being posted as an update before its upload.
internal fun AccountState.reduceStories(action: Any): AccountState {
    val reduced = stories.reduce(action, peers)
    return if (reduced === stories) this else copy(stories = reduced)
}

private fun StoriesState.reduce(
    action: Any,
    peers: PeersState,
): StoriesState = when (action) {
    is UpdateChatBlockList -> peers.chats[action.chatId]?.sender()?.let { blockingInteractions(it, action.blockList) }
        ?: this

    is UpdateUserFullInfo -> action.let { update ->
        if (update.userId in
            peers.chats
        ) this else blockingInteractions(MessageSenderUser(update.userId), update.userFullInfo.blockList)
    }

    // Workaround: TDLib answers getStory without an update, so the answer is kept unless an update came first.
    is StoryLoaded -> action.let { if (it.story.fullId in stories) this else withStory(it.story) }

    is UpdateStory -> action.let { withStory(it.story) }

    is UpdateStoryDeleted -> action.let { without(StoryFullId(it.storyPosterChatId, it.storyId)) }

    is UpdateStoryPostSucceeded -> action.let { update ->
        without(StoryFullId(update.story.posterChatId, update.oldStoryId)).withStory(update.story)
    }

    is UpdateStoryPostFailed -> action.let { without(it.story.fullId) }

    is UpdateStoryStealthMode -> action.let { update ->
        copy(
            stealthMode = StoryStealthMode(update.activeUntilDate, update.cooldownUntilDate),
        )
    }

    is UpdateFile -> action.let { withUpload(it) }

    else -> this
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
