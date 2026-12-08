package com.xbot.kotogram.feature.chats.impl.screen.list

import androidx.lifecycle.ViewModel
import com.xbot.kotogram.core.designsystem.component.AvatarShape
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.messages.ChatListRepository
import com.xbot.kotogram.core.telegram.messages.StoryListRepository
import com.xbot.kotogram.core.telegram.network.NetworkRepository
import com.xbot.kotogram.core.telegram.peers.ChatFolderRepository
import com.xbot.kotogram.core.telegram.stickers.CustomEmojiRepository
import com.xbot.kotogram.feature.chats.impl.extensions.delayedAfterReady
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import io.xbot.tdlib.api.ChatList
import io.xbot.tdlib.api.ChatListArchive
import io.xbot.tdlib.api.ChatListMain
import io.xbot.tdlib.api.StoryListArchive
import io.xbot.tdlib.api.StoryListMain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.syntax.Syntax
import org.orbitmvi.orbit.viewmodel.orbitContainer

@Inject
@ViewModelKey
@ContributesIntoMap(AccountScope::class, binding = binding<ViewModel>())
internal class ChatListViewModel(
    private val chatListRepository: ChatListRepository,
    private val storyListRepository: StoryListRepository,
    private val folderRepository: ChatFolderRepository,
    private val customEmojiRepository: CustomEmojiRepository,
    private val networkRepository: NetworkRepository,
) : ViewModel(),
    OrbitContainerHost<ChatListScreenState, ChatListScreenState, Nothing> {

    private val selected = MutableStateFlow<ChatList>(ChatListMain)
    private val count = MutableStateFlow(INITIAL_COUNT)
    private val requestedTopics = HashSet<Long>()

    @OptIn(ExperimentalCoroutinesApi::class)
    override val container = orbitContainer<ChatListScreenState, Nothing>(ChatListScreenState()) {
        repeatOnSubscription {
            coroutineScope {
                launch {
                    folderRepository.folders.collect { folders ->
                        reduce { state.copy(tabs = folders?.entries.orEmpty()) }
                    }
                }
                launch {
                    chatListRepository.archive().collect { archive -> reduce { state.copy(archive = archive) } }
                }
                launch {
                    networkRepository.networkState.delayedAfterReady().collect { connection ->
                        reduce { state.copy(connection = connection) }
                    }
                }
                launch { chatListRepository.loadMore(ChatListArchive) }
                launch {
                    for (list in [StoryListMain, StoryListArchive]) {
                        do {
                            val hasMore = storyListRepository.loadMoreActiveStories(list).getOrNull() == true
                        } while (hasMore)
                    }
                }
                val latestRows = Channel<List<ChatListRow>>(Channel.CONFLATED)
                launch {
                    for (rows in latestRows) {
                        resolveCustomEmoji(rows)
                        loadForumTopics(rows)
                    }
                }
                selected
                    .flatMapLatest { list ->
                        val mapper = ChatListRowMapper()
                        count.flatMapLatest { shown -> chatListRepository.chatList(list, shown) }
                            .map(mapper::map)
                            .distinctUntilChanged { old, new -> old === new }
                    }
                    .flowOn(Dispatchers.Default)
                    .conflate()
                    .collect { rows ->
                        reduce { state.copy(rows = rows) }
                        latestRows.trySend(rows)
                    }
            }
        }
    }

    fun onAction(action: ChatListScreenAction) {
        when (action) {
            OnEndReached -> onEndReached()
            is OnFolderSelect -> onFolderSelect(action.chatList)
            OnEditClick, OnNewStoryClick, OnComposeClick -> Unit
        }
    }

    private suspend fun Syntax<ChatListScreenState, Nothing>.resolveCustomEmoji(rows: List<ChatListRow>) {
        val missing = rows.flatMapTo(HashSet()) { it.customEmojiIds } - state.customEmoji.keys
        if (missing.isEmpty()) return
        customEmojiRepository.stickers(missing).onRight { found ->
            reduce { state.copy(customEmoji = state.customEmoji + found) }
        }
    }

    private suspend fun loadForumTopics(rows: List<ChatListRow>) {
        for (row in rows) {
            val isForum = row.avatar.shape == RoundedRect
            if (isForum && row.topics.isEmpty() && requestedTopics.add(row.chatId)) {
                chatListRepository.loadMoreForumTopics(row.chatId)
            }
        }
    }

    private fun onFolderSelect(chatList: ChatList) = intent {
        if (chatList == state.selected) return@intent
        reduce {
            state.copy(
                selected = chatList,
                rows = [],
                isComplete = false,
                loadFailed = false,
            )
        }
        count.value = INITIAL_COUNT
        selected.value = chatList
    }

    // Adapted from ChatListUI's ChatListNode: more of the list is asked for as its end comes into view.
    private fun onEndReached() = intent {
        if (state.rows.size >= count.value) {
            count.update { it + COUNT_STEP }
            return@intent
        }
        if (state.isLoading || state.isComplete) return@intent
        val list = state.selected
        reduce { state.copy(isLoading = true, loadFailed = false) }
        chatListRepository.loadMore(list).fold(
            ifLeft = { reduce { state.copy(isLoading = false, loadFailed = true) } },
            ifRight = { hasMore -> reduce { state.copy(isLoading = false, isComplete = !hasMore) } },
        )
    }

    private companion object {
        // Copied from ChatListUI's ChatListNode: .initial(count: 50).
        const val INITIAL_COUNT = 50
        const val COUNT_STEP = 50
    }
}
