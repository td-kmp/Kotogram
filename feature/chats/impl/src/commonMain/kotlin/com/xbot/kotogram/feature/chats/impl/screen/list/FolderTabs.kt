package com.xbot.kotogram.feature.chats.impl.screen.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.component.Tab
import com.xbot.kotogram.core.designsystem.component.TabRow
import com.xbot.kotogram.core.designsystem.component.Text
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.chatlist_filter_all
import com.xbot.kotogram.core.resources.stringResource
import com.xbot.kotogram.core.telegram.extensions.hasUnmutedUnread
import com.xbot.kotogram.core.telegram.extensions.unreadCount
import com.xbot.kotogram.core.telegram.peers.ChatFolderEntry
import com.xbot.kotogram.feature.chats.impl.component.customEmojiContent
import com.xbot.kotogram.feature.chats.impl.component.toPreviewString
import com.xbot.kotogram.feature.chats.impl.extensions.customEmojiIds
import io.xbot.tdlib.api.Sticker

@Composable
context(style: ChatListScreenStyleScope)
internal fun FolderTabs(
    tabs: List<ChatFolderEntry>,
    pagerState: PagerState,
    customEmoji: Map<Long, Sticker>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    TabRow(
        pagerState = pagerState,
        modifier = modifier
    ) {
        tabs.forEachIndexed { index, tab ->
            Tab(
                selected = pagerState.currentPage == index,
                onClick = { onSelect(index) }
            ) {
                FolderTitle(tab, customEmoji)
                if (tab.unreadCount > 0) FolderBadge(tab)
            }
        }
    }
}

@Composable
context(style: ChatListScreenStyleScope)
private fun FolderTitle(
    tab: ChatFolderEntry,
    customEmoji: Map<Long, Sticker>,
) {
    val name = tab.info?.name?.text
    val emojiSize = with(LocalDensity.current) { style.tabEmojiSize.toSp() }
    val title = remember(name) { name?.toPreviewString() }
    val inlineContent = remember(name, customEmoji, emojiSize) {
        name?.let { customEmojiContent(customEmoji, it.customEmojiIds().toSet(), emojiSize) }.orEmpty()
    }
    Text(
        text = title ?: AnnotatedString(stringResource(Res.string.chatlist_filter_all)),
        style = style.tabTextStyle,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        inlineContent = inlineContent,
    )
}

@Composable
context(style: ChatListScreenStyleScope)
private fun FolderBadge(tab: ChatFolderEntry) {
    Box(
        modifier = Modifier
            .height(BadgeHeight)
            .defaultMinSize(minWidth = BadgeHeight)
            .background(if (tab.hasUnmutedUnread) style.tabBadgeColor else style.tabMutedBadgeColor, CircleShape)
            .padding(horizontal = style.tabBadgePadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(tab.unreadCount.toString(), style = style.tabBadgeTextStyle, maxLines = 1)
    }
}

private val BadgeHeight = 18.dp
