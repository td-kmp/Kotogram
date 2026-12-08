package com.xbot.kotogram.feature.chats.impl.screen.search

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import arrow.core.getOrElse
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.messages.ChatListRepository
import com.xbot.kotogram.core.telegram.messages.ChatSearchRepository
import com.xbot.kotogram.core.telegram.stickers.CustomEmojiRepository
import com.xbot.kotogram.feature.chats.impl.screen.list.ChatListRow
import com.xbot.kotogram.feature.chats.impl.screen.list.ChatListRowMapper
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@AssistedInject
internal class ChatSearchViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    private val repository: ChatListRepository,
    private val searchRepository: ChatSearchRepository,
    private val customEmojiRepository: CustomEmojiRepository,
) : ViewModel() {

    @OptIn(SavedStateHandleSaveableApi::class)
    val query by savedStateHandle.saveable(saver = TextFieldState.Saver) { TextFieldState() }

    private val screen = MutableStateFlow(ChatSearchScreenState())

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    val state: StateFlow<ChatSearchScreenState> = channelFlow {
        launch {
            snapshotFlow { query.text.toString().trim() }
                .distinctUntilChanged()
                .debounce { if (it.isEmpty()) 0L else QUERY_DEBOUNCE_MILLIS }
                .flatMapLatest(::found)
                .flatMapLatest { found ->
                    val mapper = ChatListRowMapper()
                    repository.chatListEntries(found.chatIds).map { Shown(mapper.map(it), found.isRecent) }
                }
                .flowOn(Dispatchers.Default)
                .conflate()
                .collect { shown ->
                    screen.update { it.copy(rows = shown.rows, isRecent = shown.isRecent) }
                    resolveCustomEmoji(shown.rows)
                }
        }
        screen.collect(::send)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), screen.value)

    fun onAction(action: ChatSearchScreenAction) {
        when (action) {
            is OnChatOpen -> onChatOpen(action.chatId)
        }
    }

    private fun found(text: String): Flow<Found> = flow {
        if (text.isEmpty()) {
            emitAll(searchRepository.recentlyFoundChats().map { Found(it.value.orEmpty(), isRecent = true) })
        } else {
            val known = searchRepository.searchChats(text).getOrElse { [] }
            emit(Found(known, isRecent = false))
            val onServer = searchRepository.searchChatsOnServer(text).getOrElse { [] }
            emit(Found((known + onServer).distinct(), isRecent = false))
        }
    }

    private suspend fun resolveCustomEmoji(rows: List<ChatListRow>) {
        val missing = rows.flatMapTo(HashSet()) { it.customEmojiIds } - screen.value.customEmoji.keys
        if (missing.isEmpty()) return
        customEmojiRepository.stickers(missing).onRight { found ->
            screen.update { it.copy(customEmoji = it.customEmoji + found) }
        }
    }

    private fun onChatOpen(chatId: Long) = viewModelScope.launch {
        searchRepository.addRecentlyFoundChat(chatId)
    }

    private class Found(
        val chatIds: List<Long>,
        val isRecent: Boolean,
    )

    private class Shown(
        val rows: List<ChatListRow>,
        val isRecent: Boolean,
    )

    private companion object {
        const val QUERY_DEBOUNCE_MILLIS = 300L
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }

    @AssistedFactory
    @ViewModelAssistedFactoryKey(ChatSearchViewModel::class)
    @ContributesIntoMap(AccountScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): ChatSearchViewModel = create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): ChatSearchViewModel
    }
}
