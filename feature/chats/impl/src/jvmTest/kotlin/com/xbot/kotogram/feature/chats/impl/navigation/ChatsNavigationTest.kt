package com.xbot.kotogram.feature.chats.impl.navigation

import androidx.navigation3.runtime.entryProvider
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.feature.chats.api.ArchiveRoute
import com.xbot.kotogram.feature.chats.api.ChatRoute
import com.xbot.kotogram.feature.chats.api.ChatSearchRoute
import com.xbot.kotogram.feature.chats.api.ChatsRoute
import kotlin.test.Test

class ChatsNavigationTest {
    @Test
    fun `every entry is made and hashed as NavDisplay does`() {
        val screens = entryProvider<NavKey> { with(ChatsEntryProviderInstaller()) { install() } }
        listOf(ChatsRoute, ArchiveRoute, ChatSearchRoute, ChatRoute(chatId = 1)).forEach { screens(it).hashCode() }
    }
}
