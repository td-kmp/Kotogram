package com.xbot.kotogram.feature.chats.impl.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteDestination
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteItem
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.chatlist_filter_allchats
import com.xbot.kotogram.core.resources.peerlist_title_chats
import com.xbot.kotogram.core.resources.searchfield_search
import com.xbot.kotogram.core.resources.stringResource
import com.xbot.kotogram.feature.chats.api.ChatListRoute
import com.xbot.kotogram.feature.chats.api.ChatSearchRoute
import com.xbot.kotogram.feature.chats.domain.repository.ChatRepository
import com.xbot.kotogram.feature.chats.impl.extensions.toSuiteBadge
import com.xbot.kotogram.feature.chats.impl.extensions.toSuiteItem
import io.xbot.tdlib.api.ChatListMain

internal class ChatsDestination(
    private val repository: ChatRepository,
) : NavigationSuiteDestination {
    override val key: Any = ChatListRoute()

    @Composable
    override fun item(): NavigationSuiteItem {
        val tabs by remember { repository.folderTabs() }.collectAsStateWithLifecycle(emptyList())
        val folders = tabs.map { it.toSuiteItem() }
        return NavigationSuiteItem(
            key = key,
            label = stringResource(Res.string.peerlist_title_chats),
            icon = KotogramIcons.TabChats,
            badge = tabs.firstOrNull { it.chatList == ChatListMain }?.toSuiteBadge(),
            children = folders.ifEmpty {
                [NavigationSuiteItem(key, stringResource(Res.string.chatlist_filter_allchats), KotogramIcons.Message)]
            },
        )
    }
}

internal class ChatSearchDestination : NavigationSuiteDestination {
    override val key: Any = ChatSearchRoute
    override val isSearch: Boolean = true

    @Composable
    override fun item(): NavigationSuiteItem =
        NavigationSuiteItem(key, stringResource(Res.string.searchfield_search), KotogramIcons.Search)
}
