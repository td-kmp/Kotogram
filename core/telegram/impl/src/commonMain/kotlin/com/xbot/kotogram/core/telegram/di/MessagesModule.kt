package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.messages.ChatListFill
import com.xbot.kotogram.core.telegram.messages.ChatListRepository
import com.xbot.kotogram.core.telegram.messages.ChatSearchRepository
import com.xbot.kotogram.core.telegram.messages.DefaultChatListRepository
import com.xbot.kotogram.core.telegram.messages.DefaultChatSearchRepository
import com.xbot.kotogram.core.telegram.messages.DefaultLiveLocationRepository
import com.xbot.kotogram.core.telegram.messages.DefaultMessageHistoryRepository
import com.xbot.kotogram.core.telegram.messages.DefaultMessagesRepository
import com.xbot.kotogram.core.telegram.messages.DefaultPollRepository
import com.xbot.kotogram.core.telegram.messages.LiveLocationRepository
import com.xbot.kotogram.core.telegram.messages.ManagedForumTopics
import com.xbot.kotogram.core.telegram.messages.MessageHistoryRepository
import com.xbot.kotogram.core.telegram.messages.MessagesRepository
import com.xbot.kotogram.core.telegram.messages.OpenedChats
import com.xbot.kotogram.core.telegram.messages.PendingMessages
import com.xbot.kotogram.core.telegram.messages.PollRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

internal val messagesModule = module {
    scope(AccountScope) {
        scopedOf(::DefaultChatListRepository) { bind<ChatListRepository>() }
        scopedOf(::DefaultChatSearchRepository) { bind<ChatSearchRepository>() }
        scopedOf(::ChatListFill) { bind<ManagedOperation>() }
        scopedOf(::ManagedForumTopics) { bind<ManagedOperation>() }
        scopedOf(::OpenedChats)
        scopedOf(::DefaultMessageHistoryRepository) { bind<MessageHistoryRepository>() }
        scopedOf(::PendingMessages) { bind<ManagedOperation>() }
        scopedOf(::DefaultMessagesRepository) { bind<MessagesRepository>() }
        scopedOf(::DefaultLiveLocationRepository) { bind<LiveLocationRepository>() }
        scopedOf(::DefaultPollRepository) { bind<PollRepository>() }
    }
}
