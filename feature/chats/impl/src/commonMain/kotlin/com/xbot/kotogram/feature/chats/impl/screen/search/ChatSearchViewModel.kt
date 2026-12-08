package com.xbot.kotogram.feature.chats.impl.screen.search

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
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
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.syntax.Syntax
import org.orbitmvi.orbit.viewmodel.orbitContainer

@AssistedInject
internal class ChatSearchViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    private val repository: ChatListRepository,
    private val searchRepository: ChatSearchRepository,
    private val customEmojiRepository: CustomEmojiRepository,
) : ViewModel(),
    OrbitContainerHost<ChatSearchScreenState, ChatSearchScreenState, Nothing> {

    @OptIn(SavedStateHandleSaveableApi::class)
    val query by savedStateHandle.saveable(saver = TextFieldState.Saver) { TextFieldState() }

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    override val container = orbitContainer<ChatSearchScreenState, Nothing>(ChatSearchScreenState()) {
        repeatOnSubscription {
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
                    reduce { state.copy(rows = shown.rows, isRecent = shown.isRecent) }
                    resolveCustomEmoji(shown.rows)
                }
        }
    }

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

    private suspend fun Syntax<ChatSearchScreenState, Nothing>.resolveCustomEmoji(rows: List<ChatListRow>) {
        val missing = rows.flatMapTo(HashSet()) { it.customEmojiIds } - state.customEmoji.keys
        if (missing.isEmpty()) return
        customEmojiRepository.stickers(missing).onRight { found ->
            reduce { state.copy(customEmoji = state.customEmoji + found) }
        }
    }

    private fun onChatOpen(chatId: Long) = intent {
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
    }

    @AssistedFactory
    @ViewModelAssistedFactoryKey(ChatSearchViewModel::class)
    @ContributesIntoMap(AccountScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): ChatSearchViewModel = create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): ChatSearchViewModel
    }
}
