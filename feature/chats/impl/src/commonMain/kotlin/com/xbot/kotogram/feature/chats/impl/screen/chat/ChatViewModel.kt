package com.xbot.kotogram.feature.chats.impl.screen.chat

import androidx.lifecycle.ViewModel
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.peers.PeerRepository
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer

@AssistedInject
internal class ChatViewModel(
    @Assisted chatId: Long,
    repository: PeerRepository,
) : ViewModel(),
    OrbitContainerHost<ChatScreenState, ChatScreenState, Nothing> {

    override val container = orbitContainer<ChatScreenState, Nothing>(ChatScreenState()) {
        repeatOnSubscription {
            repository.chat(chatId).collect { chat ->
                reduce { state.copy(title = chat.value?.title.orEmpty()) }
            }
        }
    }

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AccountScope::class)
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(chatId: Long): ChatViewModel
    }
}
