package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.editing
import com.xbot.kotogram.core.telegram.extensions.editingList
import com.xbot.kotogram.core.telegram.extensions.fullId
import com.xbot.kotogram.core.telegram.extensions.replacing
import com.xbot.kotogram.core.telegram.extensions.sender
import com.xbot.kotogram.core.telegram.extensions.toTelegramError
import com.xbot.kotogram.core.telegram.extensions.uniqueId
import com.xbot.kotogram.core.telegram.extensions.uploadProgress
import com.xbot.kotogram.core.telegram.extensions.uploadedFile
import com.xbot.kotogram.core.telegram.messages.PendingUpload
import com.xbot.kotogram.core.telegram.messages.StoryPostResult
import com.xbot.kotogram.core.telegram.messages.StoryStealthMode
import io.xbot.tdlib.api.BlockList
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryFullId
import io.xbot.tdlib.api.StoryInteraction
import io.xbot.tdlib.api.StoryInteractions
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
internal fun AccountState.reduceStories(update: Update): AccountState {
    val reduced = stories.reduce(update, peers)
    return if (reduced === stories) this else copy(stories = reduced)
}

private fun StoriesState.reduce(
    update: Update,
    peers: PeersState,
): StoriesState = when (update) {
    is UpdateChatBlockList -> peers.chats[update.chatId]?.sender()?.let { blockingInteractions(it, update.blockList) }
        ?: this

    is UpdateUserFullInfo -> {
        if (update.userId in
            peers.chats
        ) this else blockingInteractions(MessageSenderUser(update.userId), update.userFullInfo.blockList)
    }

    is UpdateStory -> update.let { withStory(it.story) }

    is UpdateStoryDeleted -> update.let { without(StoryFullId(it.storyPosterChatId, it.storyId)) }

    is UpdateStoryPostSucceeded -> {
        without(StoryFullId(update.story.posterChatId, update.oldStoryId)).withStory(update.story)
            .copy(postResults = postResults.adding(StoryPostResult.Succeeded(update.story, update.oldStoryId)))
    }

    is UpdateStoryPostFailed -> {
        val result = StoryPostResult.Failed(update.story, update.error.toTelegramError(), update.errorType)
        without(update.story.fullId).copy(postResults = postResults.adding(result))
    }

    is UpdateStoryStealthMode -> {
        copy(
            stealthMode = StoryStealthMode(update.activeUntilDate, update.cooldownUntilDate),
        )
    }

    is UpdateFile -> update.let { withUpload(it) }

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

// Workaround: TDLib answers getStory without an update, so the answer is kept unless an update came first.
internal fun StoriesState.fillingStory(story: Story): StoriesState =
    if (story.fullId in stories) this else withStory(story)

internal fun StoriesState.acknowledgingStoryPostResult(result: StoryPostResult): StoriesState =
    if (result in postResults) copy(postResults = postResults.removing(result)) else this

// Adapted from TelegramCore's isBlockedFromStories on peers: a viewer shows the block list the sender has now.
internal fun StoriesState.blockingInteractions(
    sender: MessageSender,
    blockList: BlockList?,
): StoriesState {
    fun ListSlot<StoryInteraction, StoryInteractions>.blocking() = editingList {
        replacing({ it.uniqueId == sender }) { if (it.blockList == blockList) it else it.copy(blockList = blockList) }
    }
    val viewers = interactions.editing { _, slot -> slot.blocking() }
    val chatViewers = chatInteractions.editing { _, slot -> slot.blocking() }
    return if (viewers === interactions && chatViewers === chatInteractions) {
        this
    } else {
        copy(interactions = viewers, chatInteractions = chatViewers)
    }
}
