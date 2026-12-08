package com.xbot.kotogram.feature.chats.impl.screen.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.PreviewKotogram
import com.xbot.kotogram.core.designsystem.component.Button
import com.xbot.kotogram.core.designsystem.component.ChatListItemSeparator
import com.xbot.kotogram.core.designsystem.component.FloatingActionButton
import com.xbot.kotogram.core.designsystem.component.LocalNavigationSuite
import com.xbot.kotogram.core.designsystem.component.ProgressIndicator
import com.xbot.kotogram.core.designsystem.component.Text
import com.xbot.kotogram.core.designsystem.component.TopBar
import com.xbot.kotogram.core.designsystem.component.TopBarDefaults
import com.xbot.kotogram.core.designsystem.component.TopBarScrollBehavior
import com.xbot.kotogram.core.designsystem.component.rememberTopBarScrollBehavior
import com.xbot.kotogram.core.designsystem.component.topBarScrollSource
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.designsystem.style.rememberStyle
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.annotatedStringResource
import com.xbot.kotogram.core.resources.chatlist_emptytext
import com.xbot.kotogram.core.resources.chatlist_story
import com.xbot.kotogram.core.resources.error_anerror
import com.xbot.kotogram.core.resources.navigation_edit
import com.xbot.kotogram.core.resources.searchfield_search
import com.xbot.kotogram.core.resources.stringResource
import com.xbot.kotogram.core.resources.touchbarlabel_newchat
import com.xbot.kotogram.core.telegram.messages.ArchiveSummary
import com.xbot.kotogram.core.telegram.peers.ChatFolderEntry
import io.xbot.tdlib.api.ChatList
import io.xbot.tdlib.api.ChatListArchive
import io.xbot.tdlib.api.ChatListMain
import io.xbot.tdlib.api.ConnectionState
import io.xbot.tdlib.api.Sticker
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

@Composable
internal fun ChatListScreen(
    viewModel: ChatListViewModel,
    list: ChatList,
    onFolderSelect: (ChatList) -> Unit,
    onSearchClick: (() -> Unit)?,
    onChatClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(list) {
        viewModel.onAction(ChatListScreenAction.OnFolderSelect(list))
    }
    ChatListScreenContent(
        state = state,
        onAction = viewModel::onAction,
        onFolderSelect = onFolderSelect,
        onSearchClick = onSearchClick,
        onChatClick = onChatClick,
        modifier = modifier,
    )
}

@Composable
internal fun ChatListScreenContent(
    state: ChatListScreenState,
    onAction: (ChatListScreenAction) -> Unit,
    onFolderSelect: (ChatList) -> Unit,
    onSearchClick: (() -> Unit)?,
    onChatClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = rememberStyle(::ChatListScreenStyleScope, ChatListScreenStyle.Adaptive)
    val suite = LocalNavigationSuite.current
    val listState = rememberLazyListState()
    val bar = rememberTopBarScrollBehavior(listState)
    val primaryInBar = TopBarDefaults.primaryActionInBar
    context(style) {
        Scaffold(
            modifier = modifier,
            topBar = {
                ChatListTopBar(
                    connection = state.connection,
                    tabs = if (suite.showsChildren) emptyList() else state.tabs,
                    selected = state.selected,
                    customEmoji = state.customEmoji,
                    primaryInBar = primaryInBar,
                    scrollBehavior = bar,
                    onAction = onAction,
                    onFolderSelect = onFolderSelect,
                    onSearchClick = onSearchClick,
                )
            },
            floatingActionButton = {
                if (!primaryInBar) {
                    FloatingActionButton(
                        icon = KotogramIcons.Compose,
                        contentDescription = stringResource(Res.string.touchbarlabel_newchat),
                        onClick = { onAction(ChatListScreenAction.OnComposeClick) },
                        modifier = Modifier.animateFloatingActionButton(
                            visible = !listState.lastScrolledForward,
                            alignment = Alignment.BottomEnd,
                        ),
                    )
                }
            },
            containerColor = KotogramTheme.colors.surface,
            // Hack: without the keyboard's inset, or the keyboard leaving as the search closes lays the rows out again on every frame.
            contentWindowInsets = WindowInsets.safeDrawing.union(suite.insets).exclude(WindowInsets.ime),
        ) { contentPadding ->
            ChatList(
                rows = state.rows,
                archive = if (state.selected == ChatListMain) state.archive else null,
                customEmoji = state.customEmoji,
                listState = listState,
                contentPadding = contentPadding,
                onLoadMore = { onAction(ChatListScreenAction.OnEndReached) },
                onArchiveClick = { onFolderSelect(ChatListArchive) },
                onChatClick = onChatClick,
                modifier = Modifier.fillMaxSize().topBarScrollSource(bar),
            )
            if (state.rows.isEmpty()) {
                EmptyChatList(
                    isLoading = state.isLoading,
                    loadFailed = state.loadFailed,
                    isComplete = state.isComplete,
                    modifier = Modifier.fillMaxSize().padding(contentPadding),
                )
            }
        }
    }
}

@Composable
context(style: ChatListScreenStyleScope)
private fun ChatListTopBar(
    connection: ConnectionState?,
    tabs: List<ChatFolderEntry>,
    selected: ChatList,
    customEmoji: Map<Long, Sticker>,
    primaryInBar: Boolean,
    scrollBehavior: TopBarScrollBehavior,
    onAction: (ChatListScreenAction) -> Unit,
    onFolderSelect: (ChatList) -> Unit,
    onSearchClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val searchLabel = stringResource(Res.string.searchfield_search)
    val storyLabel = stringResource(Res.string.chatlist_story)
    val composeLabel = stringResource(Res.string.touchbarlabel_newchat)
    TopBar(
        modifier = modifier,
        title = { ChatListTitle(connection) },
        navigationIcon = if (TopBarDefaults.editInBar) {
            { EditButton(onClick = { onAction(ChatListScreenAction.OnEditClick) }) }
        } else {
            null
        },
        actions = {
            if (onSearchClick != null) {
                clickableItem(onClick = onSearchClick, icon = KotogramIcons.Search, label = searchLabel)
            }
            clickableItem(
                onClick = { onAction(ChatListScreenAction.OnNewStoryClick) },
                icon = KotogramIcons.Camera,
                label = storyLabel,
            )
            if (primaryInBar) {
                prominentItem(
                    onClick = { onAction(ChatListScreenAction.OnComposeClick) },
                    icon = KotogramIcons.Compose,
                    label = composeLabel,
                )
            }
        },
        scrollBehavior = scrollBehavior,
        style = style.barStyle,
    ) {
        if (tabs.size > 1) {
            FolderTabs(
                tabs = tabs,
                selected = selected,
                customEmoji = customEmoji,
                onSelect = onFolderSelect,
            )
        }
    }
}

@Composable
context(style: ChatListScreenStyleScope)
private fun EditButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(onClick = onClick, modifier = modifier, style = style.editButtonStyle) {
        Text(stringResource(Res.string.navigation_edit))
    }
}

@Composable
context(style: ChatListScreenStyleScope)
private fun ChatList(
    rows: List<ChatListRow>,
    archive: ArchiveSummary?,
    customEmoji: Map<Long, Sticker>,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onLoadMore: () -> Unit,
    onArchiveClick: () -> Unit,
    onChatClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount to (last >= info.totalItemsCount - END_THRESHOLD)
        }
            .distinctUntilChanged()
            .filter { it.second }
            .collect { currentOnLoadMore() }
    }
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        if (archive != null) {
            item(key = ARCHIVE_KEY, contentType = ARCHIVE_KEY) {
                ArchiveRow(
                    summary = archive,
                    separator = ChatListItemSeparator.FullWidth,
                    onClick = onArchiveClick,
                    modifier = Modifier.animateItem(),
                )
            }
        }
        itemsIndexed(
            items = rows,
            key = { _, row -> row.chatId },
            contentType = { _, _ -> CHAT_CONTENT_TYPE },
        ) { index, row ->
            val next = rows.getOrNull(index + 1)
            ChatRow(
                row = row,
                customEmoji = customEmoji,
                separator = if (next == null || (row.isPinned && !next.isPinned)) {
                    ChatListItemSeparator.FullWidth
                } else {
                    ChatListItemSeparator.Inset
                },
                onClick = { onChatClick(row.chatId) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun EmptyChatList(
    isLoading: Boolean,
    loadFailed: Boolean,
    isComplete: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        when {
            isLoading -> ProgressIndicator()

            loadFailed -> Text(stringResource(Res.string.error_anerror))

            isComplete -> Text(
                text = annotatedStringResource(Res.string.chatlist_emptytext),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@PreviewKotogram
@Composable
private fun ChatListScreenPreview(@PreviewParameter(ChatListScreenStateProvider::class) state: ChatListScreenState) {
    ChatListScreenContent(state = state, onAction = {}, onFolderSelect = {}, onSearchClick = {}, onChatClick = {})
}

private class ChatListScreenStateProvider : PreviewParameterProvider<ChatListScreenState> {
    override val values = sequenceOf(
        ChatListScreenState(rows = SampleRows),
        ChatListScreenState(isLoading = true),
        ChatListScreenState(isComplete = true),
        ChatListScreenState(loadFailed = true),
    )
}

private const val END_THRESHOLD = 10
private const val ARCHIVE_KEY = "archive"
private const val CHAT_CONTENT_TYPE = "chat"
