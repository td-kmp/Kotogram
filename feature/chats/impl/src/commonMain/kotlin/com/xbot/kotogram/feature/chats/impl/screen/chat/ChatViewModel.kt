package com.xbot.kotogram.feature.chats.impl.screen.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.peers.PeerRepository
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@AssistedInject
internal class ChatViewModel(
    @Assisted chatId: Long,
    repository: PeerRepository,
) : ViewModel() {
    val state: StateFlow<ChatScreenState> = repository.chat(chatId)
        .map { ChatScreenState(title = it.value?.title.orEmpty()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ChatScreenState())

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AccountScope::class)
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(chatId: Long): ChatViewModel
    }
}
