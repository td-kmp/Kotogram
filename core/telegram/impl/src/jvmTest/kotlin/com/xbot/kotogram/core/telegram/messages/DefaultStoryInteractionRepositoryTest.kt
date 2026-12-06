package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.peers.NotificationSettingsRepository
import com.xbot.kotogram.core.telegram.privacy.BlockedPeersRepository
import io.xbot.tdlib.api.BlockListStories
import io.xbot.tdlib.api.Chats
import io.xbot.tdlib.api.GetStoryInteractions
import io.xbot.tdlib.api.GetStoryNotificationSettingsExceptions
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.StoryInteraction
import io.xbot.tdlib.api.StoryInteractionTypeView
import io.xbot.tdlib.api.StoryInteractions
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultStoryInteractionRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-story-interactions").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun viewersLoadPageByPageAndShowABlockFromStories() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[interactions(offset = "")] =
            StoryInteractions(totalCount = 3, interactions = [view(2), view(3)], nextOffset = "2")
        tdLib.results[interactions(offset = "2")] = StoryInteractions(totalCount = 3, interactions = [view(3), view(4)])
        val repository = account.koinScope.get<StoryInteractionRepository>()

        watching(repository.storyInteractions(STORY, "", onlyContacts = false, false, false)) { viewers ->
            viewers.first { it?.interactions?.size == 2 }
            assertEquals(false, repository.loadMoreStoryInteractions(STORY, "", false, false, false).getOrNull())
            viewers.first { list -> list?.interactions?.map { it.actorId } == listOf(sender(2), sender(3), sender(4)) }
            account.koinScope.get<BlockedPeersRepository>().setMessageSenderBlockList(sender(3), BlockListStories)

            viewers.first { list ->
                list?.interactions?.single { it.actorId == sender(3) }?.blockList ==
                    BlockListStories
            }
        }
    }

    @Test
    fun storyNotificationExceptionsAreTdlibsChats() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetStoryNotificationSettingsExceptions] = Chats(totalCount = 1, chatIds = [5])
        val settings = account.koinScope.get<NotificationSettingsRepository>()

        val exceptions = settings.getStoryNotificationSettingsExceptions()

        assertEquals(listOf(5L), exceptions.getOrNull())
    }

    private fun interactions(offset: String) = GetStoryInteractions(storyId = STORY, offset = offset, limit = 50)

    private fun view(userId: Long) = StoryInteraction(actorId = sender(userId), type = StoryInteractionTypeView())

    private fun sender(userId: Long) = MessageSenderUser(userId = userId)

    private companion object {
        const val STORY = 9
    }
}
