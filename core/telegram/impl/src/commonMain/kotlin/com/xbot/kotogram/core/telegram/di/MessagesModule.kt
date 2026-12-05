package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.messages.ChatListFill
import com.xbot.kotogram.core.telegram.messages.ChatListRepository
import com.xbot.kotogram.core.telegram.messages.ChatSearchRepository
import com.xbot.kotogram.core.telegram.messages.DefaultChatListRepository
import com.xbot.kotogram.core.telegram.messages.DefaultChatSearchRepository
import com.xbot.kotogram.core.telegram.messages.ManagedForumTopics
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

internal val messagesModule = module {
    scope(AccountScope) {
        scopedOf(::DefaultChatListRepository) { bind<ChatListRepository>() }
        scopedOf(::DefaultChatSearchRepository) { bind<ChatSearchRepository>() }
        scopedOf(::ChatListFill) { bind<ManagedOperation>() }
        scopedOf(::ManagedForumTopics) { bind<ManagedOperation>() }
    }
}
