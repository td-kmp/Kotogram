package com.xbot.kotogram.feature.chats.impl.screen.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.messages.ChatListRepository
import com.xbot.kotogram.core.telegram.messages.StoryListRepository
import com.xbot.kotogram.core.telegram.network.NetworkRepository
import com.xbot.kotogram.core.telegram.peers.ChatFolderRepository
import com.xbot.kotogram.core.telegram.stickers.CustomEmojiRepository
import com.xbot.kotogram.feature.chats.impl.extensions.customEmojiIds
import com.xbot.kotogram.feature.chats.impl.extensions.delayedAfterReady
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import io.xbot.tdlib.api.ChatListArchive
import io.xbot.tdlib.api.StoryListArchive
import io.xbot.tdlib.api.StoryListMain
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Adapted from ChatListUI's ChatListControllerImpl: the screen around the lists, its folders, the archive and the connection.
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

    private val screen = MutableStateFlow(ChatListScreenState())

    val state: StateFlow<ChatListScreenState> = channelFlow {
        launch { follow() }
        screen.collect(::send)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), screen.value)

    private suspend fun follow() {
        coroutineScope {
            launch {
                folderRepository.folders.collect { folders ->
                    val tabs = folders?.entries.orEmpty()
                    screen.update { it.copy(tabs = tabs) }
                    resolveCustomEmoji(tabs.flatMap { it.info?.name?.text?.customEmojiIds().orEmpty() })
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
        }
    }

    fun onAction(action: ChatListScreenAction) {
        when (action) {
            OnEditClick, OnNewStoryClick, OnComposeClick -> Unit
        }
    }

    private suspend fun resolveCustomEmoji(ids: List<Long>) {
        val missing = ids.toSet() - screen.value.customEmoji.keys
        if (missing.isEmpty()) return
        customEmojiRepository.stickers(missing).onRight { found ->
            screen.update { it.copy(customEmoji = it.customEmoji + found) }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
