package com.xbot.kotogram.feature.chats.data.store

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.feature.chats.data.extensions.reduce
import com.xbot.kotogram.feature.chats.data.extensions.withForumTopics
import io.xbot.tdlib.api.ForumTopics
import io.xbot.tdlib.api.Update
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class ChatStore : ManagedOperation {
    val state: StateFlow<ChatsState>
        field = MutableStateFlow(ChatsState.Empty)

    override fun start(instance: TdlibInstance) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            instance.client.updates.collect { onUpdate(it) }
        }
    }

    fun putForumTopics(
        chatId: Long,
        topics: ForumTopics,
    ) {
        state.update { state -> state.withForumTopics(chatId, topics) }
    }

    private fun onUpdate(update: Update) {
        runCatching { state.update { it.reduce(update) } }
            .onFailure { Logger.e(it) { "Can't apply ${update::class.simpleName}" } }
    }
}
