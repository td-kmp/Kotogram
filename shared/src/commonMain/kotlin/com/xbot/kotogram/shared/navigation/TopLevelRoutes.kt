package com.xbot.kotogram.shared.navigation

import androidx.compose.runtime.Composable
import com.xbot.kotogram.core.designsystem.component.NavigationBarItem
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.navigation.TopLevelNavKey
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.accountviewcontroller_title
import com.xbot.kotogram.core.resources.peerlist_title_chats
import com.xbot.kotogram.core.resources.stringResource
import com.xbot.kotogram.core.telegram.extensions.hasUnmutedUnread
import com.xbot.kotogram.core.telegram.extensions.unreadCount
import com.xbot.kotogram.core.telegram.peers.ChatFolders
import com.xbot.kotogram.feature.chats.api.ChatSearchRoute
import com.xbot.kotogram.feature.chats.api.ChatsRoute
import com.xbot.kotogram.feature.settings.api.SettingsRoute
import io.xbot.tdlib.api.ChatListMain

// Adapted from AnilibriaRefresh's TopLevelRoutes and Now in Android's TOP_LEVEL_NAV_ITEMS: the account's tabs in their order.
internal val TopLevelRoutes: Set<TopLevelNavKey> = [ChatsRoute, ChatSearchRoute, SettingsRoute]

@Composable
internal fun navigationBarItems(chatFolders: ChatFolders?): List<NavigationBarItem> {
    val main = chatFolders?.entries?.firstOrNull { it.chatList == ChatListMain }
    val unread = main?.unreadCount ?: 0
    return [
        NavigationBarItem(
            key = ChatsRoute,
            label = stringResource(Res.string.peerlist_title_chats),
            icon = KotogramIcons.TabChats,
            badge = unread.takeIf { it > 0 }?.toString(),
            mutedBadge = main?.hasUnmutedUnread == false,
        ),
        NavigationBarItem(
            key = SettingsRoute,
            label = stringResource(Res.string.accountviewcontroller_title),
            icon = KotogramIcons.TabSettings,
        ),
    ]
}
