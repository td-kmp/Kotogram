package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.staleForumTopics
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.ForumTopicKey
import com.xbot.kotogram.core.telegram.store.withForumTopic
import com.xbot.kotogram.core.telegram.store.withoutForumTopic
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.GetForumTopic
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Adapted from TelegramCore's managedForumTopicListHoles: a topic TDLib changed without sending it is asked again.
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
class ManagedForumTopics(
    private val client: TdClient,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val store: AccountStore,
) : ManagedOperation {
    override fun start() {
        scope.launch {
            val asked = mutableSetOf<ForumTopicKey>()
            store.state.map { it.staleForumTopics() }.distinctUntilChanged().collect { stale ->
                asked.retainAll(stale)
                for (key in stale - asked) {
                    asked += key
                    launch { refetch(key) }
                }
            }
        }
    }

    private suspend fun refetch(key: ForumTopicKey) {
        client.request(GetForumTopic(chatId = key.chatId, forumTopicId = key.forumTopicId)).fold(
            ifLeft = { error ->
                if (error is TelegramError.NotFound || (error as? TelegramError.Request)?.code == BAD_REQUEST) {
                    store.update {
                        it.copy(forumTopics = it.forumTopics.withoutForumTopic(key.chatId, key.forumTopicId))
                    }
                }
            },
            ifRight = { topic ->
                store.update { it.copy(forumTopics = it.forumTopics.withForumTopic(key.chatId, topic)) }
            },
        )
    }

    private companion object {
        const val BAD_REQUEST = 400
    }
}
