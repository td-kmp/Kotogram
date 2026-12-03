package com.xbot.kotogram.feature.chats.impl.di

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.entryProvider
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.feature.chats.api.ChatListRoute
import com.xbot.kotogram.feature.chats.api.ChatRoute
import com.xbot.kotogram.feature.chats.api.ChatSearchRoute
import org.koin.compose.navigation3.EntryProviderInstaller
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.koinApplication
import kotlin.test.Test

class ChatsImplModuleTest {
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun `every entry is made and hashed as NavDisplay does`() {
        val koin = koinApplication { modules(chatsImplModule) }.koin
        try {
            val installers = koin.getAll<EntryProviderInstaller>()
            val screens = entryProvider<NavKey> {
                @Suppress("UNCHECKED_CAST")
                installers.forEach { (this as EntryProviderScope<Any>).it() }
            }
            listOf(ChatListRoute(), ChatSearchRoute, ChatRoute(chatId = 1)).forEach { screens(it).hashCode() }
        } finally {
            koin.close()
        }
    }
}
