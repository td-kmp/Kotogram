package com.xbot.kotogram.feature.chats.data.di

import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.feature.chats.data.repository.DefaultChatRepository
import com.xbot.kotogram.feature.chats.data.repository.DefaultChatSearchRepository
import com.xbot.kotogram.feature.chats.data.store.ChatStore
import com.xbot.kotogram.feature.chats.domain.repository.ChatRepository
import com.xbot.kotogram.feature.chats.domain.repository.ChatSearchRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

val chatsDataModule = module {
    scope(AccountScope) {
        scopedOf(::ChatStore) { bind<ManagedOperation>() }
        scopedOf(::DefaultChatRepository) { bind<ChatRepository>() }
        scopedOf(::DefaultChatSearchRepository) { bind<ChatSearchRepository>() }
    }
}
