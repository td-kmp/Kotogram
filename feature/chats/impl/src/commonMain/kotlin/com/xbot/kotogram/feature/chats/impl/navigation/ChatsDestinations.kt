package com.xbot.kotogram.feature.chats.impl.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteBadge
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteDestination
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteItem
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.chatlist_filter_allchats
import com.xbot.kotogram.core.resources.peerlist_title_chats
import com.xbot.kotogram.core.resources.searchfield_search
import com.xbot.kotogram.core.resources.stringResource
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.peers.ChatFolderRepository
import com.xbot.kotogram.feature.chats.api.ChatListRoute
import com.xbot.kotogram.feature.chats.api.ChatSearchRoute
import com.xbot.kotogram.feature.chats.impl.extensions.hasUnmutedUnread
import com.xbot.kotogram.feature.chats.impl.extensions.unreadCount
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding

@Inject
@ContributesIntoSet(AccountScope::class, binding = binding<NavigationSuiteDestination>())
internal class ChatsDestination(
    private val folderRepository: ChatFolderRepository,
) : NavigationSuiteDestination {
    override val key: Any = ChatListRoute()

    @Composable
    override fun item(): NavigationSuiteItem {
        val chatFolders by folderRepository.folders.collectAsStateWithLifecycle()
        val tabs = chatFolders?.entries.orEmpty()
        val allChats = stringResource(Res.string.chatlist_filter_allchats)
        val folders = tabs.map { tab ->
            NavigationSuiteItem(
                key = ChatListRoute(tab.chatList),
                label = tab.info?.name?.text?.text ?: allChats,
                icon = if (tab.info == null) KotogramIcons.Message else KotogramIcons.Folder,
                badge = if (tab.unreadCount >
                    0
                ) NavigationSuiteBadge(tab.unreadCount.toString(), !tab.hasUnmutedUnread) else null,
            )
        }
        return NavigationSuiteItem(
            key = key,
            label = stringResource(Res.string.peerlist_title_chats),
            icon = KotogramIcons.TabChats,
            badge = folders.firstOrNull { it.key == key }?.badge,
            children = folders.ifEmpty { [NavigationSuiteItem(key, allChats, KotogramIcons.Message)] },
        )
    }
}

@Inject
@ContributesIntoSet(AccountScope::class, binding = binding<NavigationSuiteDestination>())
internal class ChatSearchDestination : NavigationSuiteDestination {
    override val key: Any = ChatSearchRoute
    override val isSearch: Boolean = true

    @Composable
    override fun item(): NavigationSuiteItem =
        NavigationSuiteItem(key, stringResource(Res.string.searchfield_search), KotogramIcons.Search)
}
