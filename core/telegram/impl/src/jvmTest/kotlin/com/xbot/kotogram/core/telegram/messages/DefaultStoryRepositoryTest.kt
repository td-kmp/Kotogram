package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.account.values
import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GetStory
import io.xbot.tdlib.api.LocalFile
import io.xbot.tdlib.api.Photo
import io.xbot.tdlib.api.PhotoSize
import io.xbot.tdlib.api.RemoteFile
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryContentPhoto
import io.xbot.tdlib.api.StoryFullId
import io.xbot.tdlib.api.StoryPrivacySettingsEveryone
import io.xbot.tdlib.api.UpdateFile
import io.xbot.tdlib.api.UpdateStory
import io.xbot.tdlib.api.UpdateStoryDeleted
import io.xbot.tdlib.api.UpdateStoryPostSucceeded
import io.xbot.tdlib.api.UpdateStoryStealthMode
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultStoryRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-stories").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aStoryIsAskedOnceThenFollowsTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[GetStory(storyPosterChatId = CHAT, storyId = 1)] = story(1)
        val stories = account.test.storyRepository

        watching(stories.story(CHAT, 1).values()) { story ->
            story.first { it?.isEdited == false }
            tdLib.sendUpdate(client, UpdateStory(story(1).copy(isEdited = true)))
            story.first { it?.isEdited == true }
            tdLib.sendUpdate(client, UpdateStoryDeleted(storyPosterChatId = CHAT, storyId = 1))

            story.first { it == null }
        }
    }

    @Test
    fun aStoryBeingPostedShowsItsUploadUntilItIsPosted() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val stories = account.test.storyRepository
        val posting = StoryFullId(posterChatId = CHAT, storyId = POSTING)

        watching(stories.storyPostResults) { results ->
            tdLib.sendUpdate(client, UpdateStory(story(POSTING, file(uploadedSize = 0)).copy(isBeingPosted = true)))
            stories.storyUploadProgress.first { it[posting] == 0f }
            tdLib.sendUpdate(client, UpdateFile(file(uploadedSize = SIZE / 2)))
            stories.storyUploadProgress.first { it[posting] == 0.5f }
            tdLib.sendUpdate(client, UpdateStoryPostSucceeded(story = story(2), oldStoryId = POSTING))

            stories.storyUploadProgress.first { it.isEmpty() }
            val posted = results.first { it?.isNotEmpty() == true }!!.single()
            assertEquals(2, (posted as StoryPostResult.Succeeded).story.id)
            stories.acknowledgeStoryPostResult(posted)
            results.first { it?.isEmpty() == true }
        }
    }

    @Test
    fun theStealthModeFollowsTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val stories = account.test.storyRepository

        tdLib.sendUpdate(client, UpdateStoryStealthMode(activeUntilDate = 100, cooldownUntilDate = 200))

        stories.stealthMode.first { it == StoryStealthMode(activeUntilDate = 100, cooldownUntilDate = 200) }
    }

    private fun story(
        id: Int,
        photo: File = file(uploadedSize = SIZE),
    ) = Story(
        id = id,
        posterChatId = CHAT,
        privacySettings = StoryPrivacySettingsEveryone(),
        content = StoryContentPhoto(Photo(sizes = [PhotoSize(type = "y", photo = photo, width = 10, height = 10)])),
        caption = FormattedText(),
    )

    private fun file(uploadedSize: Long) = File(
        id = FILE,
        size = SIZE,
        local = LocalFile(),
        remote = RemoteFile(uploadedSize = uploadedSize, isUploadingActive = uploadedSize < SIZE),
    )

    private companion object {
        const val CHAT = 1L
        const val POSTING = 7
        const val FILE = 70
        const val SIZE = 100L
    }
}
