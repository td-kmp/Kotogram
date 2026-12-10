package com.xbot.kotogram.feature.chats.impl.screen.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.messages.ChatListRepository
import com.xbot.kotogram.core.telegram.stickers.CustomEmojiRepository
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import io.xbot.tdlib.api.ChatList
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

// Adapted from ChatListUI's ChatListNode: one list of the screen, a folder or the archive, loaded as its end comes into view.
@AssistedInject
internal class ChatListPageViewModel(
    @Assisted private val list: ChatList,
    private val chatListRepository: ChatListRepository,
    private val customEmojiRepository: CustomEmojiRepository,
) : ViewModel() {

    private val count = MutableStateFlow(INITIAL_COUNT)
    private val requestedTopics = HashSet<Long>()
    private val page = MutableStateFlow(ChatListPageState())

    val state: StateFlow<ChatListPageState> = channelFlow {
        launch { follow() }
        page.collect(::send)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), page.value)

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun follow() {
        coroutineScope {
            val latestRows = Channel<List<ChatListRow>>(Channel.CONFLATED)
            launch {
                for (rows in latestRows) {
                    resolveCustomEmoji(rows)
                    loadForumTopics(rows)
                }
            }
            val mapper = ChatListRowMapper()
            count
                .flatMapLatest { shown -> chatListRepository.chatList(list, shown) }
                .map(mapper::map)
                .distinctUntilChanged { old, new -> old === new }
                .flowOn(Dispatchers.Default)
                .conflate()
                .collect { rows ->
                    page.update { it.copy(rows = rows) }
                    latestRows.trySend(rows)
                }
        }
    }

    // Adapted from ChatListUI's ChatListNode: more of the list is asked for as its end comes into view.
    fun loadMore() = viewModelScope.launch {
        if (page.value.rows.size >= count.value) {
            count.update { it + COUNT_STEP }
            return@launch
        }
        if (page.value.isLoading || page.value.isComplete) return@launch
        page.update { it.copy(isLoading = true, loadFailed = false) }
        chatListRepository.loadMore(list).fold(
            ifLeft = { page.update { it.copy(isLoading = false, loadFailed = true) } },
            ifRight = { hasMore -> page.update { it.copy(isLoading = false, isComplete = !hasMore) } },
        )
    }

    private suspend fun resolveCustomEmoji(rows: List<ChatListRow>) {
        val missing = rows.flatMapTo(HashSet()) { it.customEmojiIds } - page.value.customEmoji.keys
        if (missing.isEmpty()) return
        customEmojiRepository.stickers(missing).onRight { found ->
            page.update { it.copy(customEmoji = it.customEmoji + found) }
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

    private companion object {
        // Copied from ChatListUI's ChatListNode: .initial(count: 50).
        const val INITIAL_COUNT = 50
        const val COUNT_STEP = 50
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AccountScope::class)
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(list: ChatList): ChatListPageViewModel
    }
}
