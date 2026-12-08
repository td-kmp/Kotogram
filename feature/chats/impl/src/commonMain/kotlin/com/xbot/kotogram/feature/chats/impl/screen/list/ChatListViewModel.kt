package com.xbot.kotogram.feature.chats.impl.screen.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Inject
@ViewModelKey
@ContributesIntoMap(AccountScope::class, binding = binding<ViewModel>())
internal class ChatListViewModel(
    private val chatListRepository: ChatListRepository,
    private val storyListRepository: StoryListRepository,
    private val folderRepository: ChatFolderRepository,
    private val customEmojiRepository: CustomEmojiRepository,
    private val networkRepository: NetworkRepository,
) : ViewModel() {

    private val selected = MutableStateFlow<ChatList>(ChatListMain)
    private val count = MutableStateFlow(INITIAL_COUNT)
    private val requestedTopics = HashSet<Long>()

    private val screen = MutableStateFlow(ChatListScreenState())

    val state: StateFlow<ChatListScreenState> = channelFlow {
        launch { follow() }
        screen.collect(::send)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), screen.value)

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun follow() {
        coroutineScope {
            launch {
                folderRepository.folders.collect { folders ->
                    screen.update { it.copy(tabs = folders?.entries.orEmpty()) }
                }
            }
            launch {
                chatListRepository.archive().collect { archive -> screen.update { it.copy(archive = archive) } }
            }
            launch {
                networkRepository.networkState.delayedAfterReady().collect { connection ->
                    screen.update { it.copy(connection = connection) }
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
                    screen.update { it.copy(rows = rows) }
                    latestRows.trySend(rows)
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

    private suspend fun resolveCustomEmoji(rows: List<ChatListRow>) {
        val missing = rows.flatMapTo(HashSet()) { it.customEmojiIds } - screen.value.customEmoji.keys
        if (missing.isEmpty()) return
        customEmojiRepository.stickers(missing).onRight { found ->
            screen.update { it.copy(customEmoji = it.customEmoji + found) }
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

    private fun onFolderSelect(chatList: ChatList) {
        if (chatList == screen.value.selected) return
        screen.update {
            it.copy(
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
    private fun onEndReached() = viewModelScope.launch {
        if (screen.value.rows.size >= count.value) {
            count.update { it + COUNT_STEP }
            return@launch
        }
        if (screen.value.isLoading || screen.value.isComplete) return@launch
        val list = screen.value.selected
        screen.update { it.copy(isLoading = true, loadFailed = false) }
        chatListRepository.loadMore(list).fold(
            ifLeft = { screen.update { it.copy(isLoading = false, loadFailed = true) } },
            ifRight = { hasMore -> screen.update { it.copy(isLoading = false, isComplete = !hasMore) } },
        )
    }

    private companion object {
        // Copied from ChatListUI's ChatListNode: .initial(count: 50).
        const val INITIAL_COUNT = 50
        const val COUNT_STEP = 50
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
