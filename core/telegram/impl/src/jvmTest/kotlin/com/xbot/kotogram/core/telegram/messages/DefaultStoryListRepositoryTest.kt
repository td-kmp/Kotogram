package com.xbot.kotogram.core.telegram.messages

import com.jamal_aliev.paginator.core.page.PaginatorUiState
import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.items
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.ChatActiveStories
import io.xbot.tdlib.api.Error
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GetChatPostedToChatPageStories
import io.xbot.tdlib.api.GetChatStoryAlbums
import io.xbot.tdlib.api.GetStoryAlbumStories
import io.xbot.tdlib.api.LoadActiveStories
import io.xbot.tdlib.api.Photo
import io.xbot.tdlib.api.ReorderStoryAlbumStories
import io.xbot.tdlib.api.Stories
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryAlbum
import io.xbot.tdlib.api.StoryAlbums
import io.xbot.tdlib.api.StoryContentPhoto
import io.xbot.tdlib.api.StoryInfo
import io.xbot.tdlib.api.StoryListArchive
import io.xbot.tdlib.api.StoryListMain
import io.xbot.tdlib.api.StoryPrivacySettingsEveryone
import io.xbot.tdlib.api.UpdateChatActiveStories
import io.xbot.tdlib.api.UpdateStory
import io.xbot.tdlib.api.UpdateStoryDeleted
import io.xbot.tdlib.api.UpdateStoryListChatCount
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultStoryListRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-story-lists").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun activeStoriesAreSortedByTdlibsOrderUntilTheListEnds() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[LoadActiveStories(StoryListMain)] = Error(404, "Not Found")
        val lists = account.koinScope.get<StoryListRepository>()

        tdLib.sendUpdate(client, UpdateChatActiveStories(active(chatId = 2, order = 10)))
        tdLib.sendUpdate(client, UpdateChatActiveStories(active(chatId = 3, order = 20)))
        tdLib.sendUpdate(client, UpdateChatActiveStories(active(chatId = 4, order = 30, list = StoryListArchive)))
        tdLib.sendUpdate(client, UpdateStoryListChatCount(storyList = StoryListMain, chatCount = 5))

        watching(lists.activeStories(StoryListMain)) { main ->
            main.first { list ->
                list?.items?.map { it.chatId } == listOf(3L, 2L) && list.totalCount == 5 && !list.canLoadMore
            }
            assertEquals(false, lists.loadMoreActiveStories(StoryListMain).getOrNull())
        }
    }

    @Test
    fun aChatTdlibKeepsOutOfTheListIsLeftOut() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[LoadActiveStories(StoryListMain)] = Error(404, "Not Found")

        tdLib.sendUpdate(client, UpdateChatActiveStories(active(chatId = 2, order = 10)))
        tdLib.sendUpdate(client, UpdateChatActiveStories(active(chatId = 3, order = 0)))
        account.koinScope.get<AccountStore>().state.first { 3L in it.activeStories }

        val main = account.koinScope.get<StoryListRepository>().activeStories(StoryListMain).first()
        assertEquals(listOf(2L), main.items.map { it.chatId })
    }

    @Test
    fun aChatPageFollowsItsStoriesAndPins() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[GetChatPostedToChatPageStories(chatId = CHAT, limit = 50)] =
            Stories(totalCount = 3, stories = [story(2), story(9), story(5)], pinnedStoryIds = [2])
        val lists = account.koinScope.get<StoryListRepository>()

        val page = lists.chatPostedToChatPageStoriesContext(CHAT)
        page.state.first { ids(it) == [2, 9, 5] }
        assertEquals([2], page.firstPage.value?.pinnedStoryIds)
        tdLib.sendUpdate(client, UpdateStory(story(7)))
        page.state.first { ids(it) == [2, 9, 7, 5] }
        tdLib.sendUpdate(client, UpdateStory(story(9).copy(isPostedToChatPage = false)))
        page.state.first { ids(it) == [2, 7, 5] }
        lists.setChatPinnedStories(CHAT, [5])
        page.state.first { ids(it) == [5, 7, 2] }
        assertEquals([5], page.firstPage.value?.pinnedStoryIds)
        tdLib.sendUpdate(client, UpdateStoryDeleted(storyPosterChatId = CHAT, storyId = 5))

        page.state.first { ids(it) == [7, 2] }
        assertEquals([], page.firstPage.value?.pinnedStoryIds)
        page.close()
    }

    @Test
    fun anAlbumAsksItsStoriesAgainWhenOneJoinsOrTheyAreReordered() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[GetChatStoryAlbums(chatId = CHAT)] = StoryAlbums([StoryAlbum(id = ALBUM, name = "Trips")])
        val albumPage = GetStoryAlbumStories(chatId = CHAT, storyAlbumId = ALBUM, limit = 50)
        tdLib.results[albumPage] =
            Stories(totalCount = 2, stories = [story(3, albumIds = [ALBUM]), story(4, albumIds = [ALBUM])])
        tdLib.results[ReorderStoryAlbumStories(chatId = CHAT, storyAlbumId = ALBUM, storyIds = [4])] =
            StoryAlbum(id = ALBUM, name = "Trips")
        val lists = account.koinScope.get<StoryListRepository>()

        val album = lists.storyAlbumStoriesContext(CHAT, ALBUM)
        album.state.first { ids(it) == [3, 4] }
        tdLib.results[albumPage] = Stories(totalCount = 3, stories = [8, 3, 4].map { story(it, albumIds = [ALBUM]) })
        tdLib.sendUpdate(client, UpdateStory(story(8, albumIds = [ALBUM])))
        album.state.first { ids(it) == [8, 3, 4] }
        assertEquals(3, album.totalCount.value)
        tdLib.results[albumPage] = Stories(totalCount = 3, stories = [4, 8, 3].map { story(it, albumIds = [ALBUM]) })
        lists.reorderStoryAlbumStories(CHAT, ALBUM, [4])

        album.state.first { ids(it) == [4, 8, 3] }
        album.close()
        lists.chatStoryAlbums(CHAT).first { it?.singleOrNull()?.name == "Trips" }
    }

    private fun ids(state: PaginatorUiState<Story>) = state.items.map { it.id }

    private fun active(
        chatId: Long,
        order: Long,
        list: io.xbot.tdlib.api.StoryList = StoryListMain,
    ) = ChatActiveStories(chatId = chatId, list = list, order = order, stories = [StoryInfo(storyId = 1)])

    private fun story(
        id: Int,
        albumIds: List<Int> = [],
    ) = Story(
        id = id,
        posterChatId = CHAT,
        date = id,
        isPostedToChatPage = true,
        albumIds = albumIds,
        privacySettings = StoryPrivacySettingsEveryone(),
        content = StoryContentPhoto(Photo()),
        caption = FormattedText(),
    )

    private companion object {
        const val CHAT = 1L
        const val ALBUM = 6
    }
}
