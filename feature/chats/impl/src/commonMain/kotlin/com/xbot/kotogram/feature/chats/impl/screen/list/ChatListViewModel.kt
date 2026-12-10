package com.xbot.kotogram.feature.chats.impl.screen.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.account.AccountRepository
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.messages.ChatListRepository
import com.xbot.kotogram.core.telegram.messages.StoryListRepository
import com.xbot.kotogram.core.telegram.network.NetworkRepository
import com.xbot.kotogram.core.telegram.peers.ChatFolderRepository
import com.xbot.kotogram.core.telegram.peers.PeerRepository
import com.xbot.kotogram.core.telegram.stickers.CustomEmojiRepository
import com.xbot.kotogram.feature.chats.impl.extensions.customEmojiIds
import com.xbot.kotogram.feature.chats.impl.extensions.delayedAfterReady
import com.xbot.kotogram.feature.chats.impl.extensions.letters
import com.xbot.kotogram.feature.chats.impl.extensions.storiesModel
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ChatActiveStories
import io.xbot.tdlib.api.ChatListArchive
import io.xbot.tdlib.api.StoryListArchive
import io.xbot.tdlib.api.StoryListMain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Adapted from ChatListUI's ChatListControllerImpl: the screen around the lists, its folders, the archive and the connection.
@Inject
@ViewModelKey
@ContributesIntoMap(AccountScope::class, binding = binding<ViewModel>())
internal class ChatListViewModel(
    private val accountId: AccountRecordId,
    private val accountRepository: AccountRepository,
    private val chatListRepository: ChatListRepository,
    private val storyListRepository: StoryListRepository,
    private val peerRepository: PeerRepository,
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
            launch { stories().collect { rows -> screen.update { it.copy(stories = rows) } } }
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
            OnEditClick, OnNewStoryClick, OnComposeClick, is OnStoryClick -> Unit
        }
    }

    // Adapted from TelegramCore's StorySubscriptionsContext: the account's own item first, then the main list's chats.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun stories(): Flow<List<StoryPeerRow>> = accountRepository.activeAccounts
        .map { accounts -> accounts.accounts.firstOrNull { it.id == accountId }?.userId }
        .filterNotNull()
        .distinctUntilChanged()
        .flatMapLatest { myUserId ->
            storyListRepository.activeStories(StoryListMain)
                .map { list -> list.items.filter { it.chatId != myUserId } }
                .distinctUntilChanged()
                .flatMapLatest { active ->
                    val own = combine(
                        peerRepository.chat(myUserId),
                        storyListRepository.chatActiveStories(myUserId),
                    ) { chat, stories -> chat.value?.storyPeerRow(stories.value, title = null) }
                    val others = active.map { stories ->
                        peerRepository.chat(stories.chatId).map {
                            it.value?.let { chat -> chat.storyPeerRow(stories, chat.title) }
                        }
                    }
                    combine([own] + others) { rows -> rows.filterNotNull() }
                }
        }
        .flowOn(Dispatchers.Default)

    private fun Chat.storyPeerRow(
        stories: ChatActiveStories?,
        title: String?,
    ) = StoryPeerRow(
        chatId = id,
        title = title,
        avatar = AvatarModel(
            photo = photo?.small,
            thumbnail = photo?.minithumbnail?.data,
            letters = letters(),
            colorIndex = accentColorId,
        ),
        stories = stories?.storiesModel(),
    )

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
