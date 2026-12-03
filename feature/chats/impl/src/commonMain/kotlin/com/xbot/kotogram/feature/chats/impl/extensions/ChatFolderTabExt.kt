package com.xbot.kotogram.feature.chats.impl.extensions

import androidx.compose.runtime.Composable
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteBadge
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteItem
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.chatlist_filter_allchats
import com.xbot.kotogram.core.resources.stringResource
import com.xbot.kotogram.feature.chats.api.ChatListRoute
import com.xbot.kotogram.feature.chats.domain.model.ChatFolderTab

internal fun ChatFolderTab.toSuiteBadge(): NavigationSuiteBadge? =
    if (unreadCount > 0) NavigationSuiteBadge(unreadCount.toString(), muted = !hasUnmutedUnread) else null

@Composable
internal fun ChatFolderTab.toSuiteItem(): NavigationSuiteItem = NavigationSuiteItem(
    key = ChatListRoute(chatList),
    label = folder?.name?.text?.text ?: stringResource(Res.string.chatlist_filter_allchats),
    icon = if (folder == null) KotogramIcons.Message else KotogramIcons.Folder,
    badge = toSuiteBadge(),
)
