package com.xbot.kotogram.shared.root

import androidx.compose.runtime.Composable
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteBadge
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteItem
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.accountviewcontroller_title
import com.xbot.kotogram.core.resources.chatlist_filter_allchats
import com.xbot.kotogram.core.resources.peerlist_title_chats
import com.xbot.kotogram.core.resources.searchfield_search
import com.xbot.kotogram.core.resources.stringResource
import com.xbot.kotogram.core.telegram.extensions.hasUnmutedUnread
import com.xbot.kotogram.core.telegram.extensions.unreadCount
import com.xbot.kotogram.core.telegram.peers.ChatFolderEntry
import com.xbot.kotogram.core.telegram.peers.ChatFolders
import com.xbot.kotogram.feature.chats.api.ChatListRoute
import com.xbot.kotogram.feature.chats.api.ChatSearchRoute
import com.xbot.kotogram.feature.settings.api.SettingsRoute

// Adapted from Now in Android's TOP_LEVEL_NAV_ITEMS: the shell's tabs in their order, chats with a folder each.
@Composable
internal fun topLevelNavItems(chatFolders: ChatFolders?): List<NavigationSuiteItem> {
    val allChats = stringResource(Res.string.chatlist_filter_allchats)
    val chats = ChatListRoute()
    val folders = chatFolders?.entries.orEmpty().map { folder -> folderItem(folder, allChats) }
    return [
        NavigationSuiteItem(
            key = chats,
            label = stringResource(Res.string.peerlist_title_chats),
            icon = KotogramIcons.TabChats,
            badge = folders.firstOrNull { it.key == chats }?.badge,
            children = folders.ifEmpty { [NavigationSuiteItem(chats, allChats, KotogramIcons.Message)] },
        ),
        NavigationSuiteItem(
            key = SettingsRoute,
            label = stringResource(Res.string.accountviewcontroller_title),
            icon = KotogramIcons.TabSettings,
        ),
    ]
}

@Composable
internal fun searchNavItem(): NavigationSuiteItem =
    NavigationSuiteItem(ChatSearchRoute, stringResource(Res.string.searchfield_search), KotogramIcons.Search)

private fun folderItem(
    folder: ChatFolderEntry,
    allChats: String,
): NavigationSuiteItem = NavigationSuiteItem(
    key = ChatListRoute(folder.chatList),
    label = folder.info?.name?.text?.text ?: allChats,
    icon = if (folder.info == null) KotogramIcons.Message else KotogramIcons.Folder,
    badge = folder.unreadCount.takeIf { it > 0 }?.let { NavigationSuiteBadge(it.toString(), !folder.hasUnmutedUnread) },
)
