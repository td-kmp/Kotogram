package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.staleForumTopics
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.ForumTopicKey
import com.xbot.kotogram.core.telegram.store.ForumTopicsAction
import io.xbot.tdlib.api.GetForumTopic
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Adapted from TelegramCore's managedForumTopicListHoles: a topic TDLib changed without sending it is asked again.
internal class ManagedForumTopics(
    private val store: AccountStore,
) : ManagedOperation {
    override fun start(instance: TdlibInstance) {
        instance.scope.launch {
            val asked = mutableSetOf<ForumTopicKey>()
            store.state.map { it.staleForumTopics() }.distinctUntilChanged().collect { stale ->
                asked.retainAll(stale)
                for (key in stale - asked) {
                    asked += key
                    launch { refetch(instance, key) }
                }
            }
        }
    }

    private suspend fun refetch(
        instance: TdlibInstance,
        key: ForumTopicKey,
    ) {
        instance.client.request(GetForumTopic(chatId = key.chatId, forumTopicId = key.forumTopicId)).fold(
            ifLeft = { error ->
                if (error is TelegramError.NotFound || (error as? TelegramError.Request)?.code == BAD_REQUEST) {
                    store.dispatch(ForumTopicsAction.TopicRemoved(key.chatId, key.forumTopicId))
                }
            },
            ifRight = { store.dispatch(ForumTopicsAction.TopicLoaded(key.chatId, it)) },
        )
    }

    private companion object {
        const val BAD_REQUEST = 400
    }
}
