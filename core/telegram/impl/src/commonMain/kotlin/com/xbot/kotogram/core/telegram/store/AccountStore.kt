package com.xbot.kotogram.core.telegram.store

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import io.xbot.tdlib.api.ForumTopic
import io.xbot.tdlib.api.ForumTopics
import io.xbot.tdlib.api.Update
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Adapted from TelegramCore's AccountStateManager: the account's updates folded in order into one state.
internal class AccountStore : ManagedOperation {
    val state: StateFlow<AccountState>
        field = MutableStateFlow(AccountState())

    override fun start(instance: TdlibInstance) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            instance.client.updates.collect(::reduce)
        }
    }

    fun applyForumTopics(
        chatId: Long,
        offset: ForumTopicsOffset,
        page: ForumTopics,
    ) = state.update { ForumTopicsReducer.withPage(it, chatId, offset, page) }

    fun applyForumTopic(
        chatId: Long,
        topic: ForumTopic,
    ) = state.update { ForumTopicsReducer.withTopic(it, chatId, topic) }

    fun removeForumTopic(
        chatId: Long,
        forumTopicId: Int,
    ) = state.update { ForumTopicsReducer.withoutTopic(it, chatId, forumTopicId) }

    fun update(transform: (AccountState) -> AccountState) = state.update(transform)

    private fun reduce(update: Update) {
        runCatching { state.update { reduce(it, update) } }
            .onFailure { Logger.e(it) { "${update::class.simpleName} wasn't applied" } }
    }

    companion object {
        fun reduce(
            state: AccountState,
            update: Update,
        ): AccountState = REDUCERS.fold(state) { reduced, reducer -> reducer(reduced, update) }

        // Workaround: BlockListsReducer and ChatListsReducer read old values before Peers and Chats replace them.
        private val REDUCERS: List<(AccountState, Update) -> AccountState> = [
            BlockListsReducer::reduce,
            PeersReducer::reduce,
            ChatListsReducer::reduce,
            ChatsReducer::reduce,
            ForumTopicsReducer::reduce,
            ChatActivitiesReducer::reduce,
            ActiveStoriesReducer::reduce,
            NotificationSettingsReducer::reduce,
            NotificationsReducer::reduce,
            StickersReducer::reduce,
            LiveLocationsReducer::reduce,
            ContactsReducer::reduce,
            ReactionsReducer::reduce,
            SpeechRecognitionReducer::reduce,
            OnlineMemberCountsReducer::reduce,
            PaymentsReducer::reduce,
            AccountDataReducer::reduce,
            PrivacyReducer::reduce,
            ThemesReducer::reduce,
            StoriesReducer::reduce,
            StoryListsReducer::reduce,
            WebAppsReducer::reduce,
            BotsReducer::reduce,
            AiComposeReducer::reduce,
            CallsReducer::reduce,
            GroupCallsReducer::reduce,
            NoticesReducer::reduce,
            WalletReducer::reduce,
            OptionsReducer::reduce,
        ]
    }
}
