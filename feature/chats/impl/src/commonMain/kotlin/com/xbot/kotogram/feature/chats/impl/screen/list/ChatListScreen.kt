package com.xbot.kotogram.feature.chats.impl.screen.list

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.PreviewKotogram
import com.xbot.kotogram.core.designsystem.component.Button
import com.xbot.kotogram.core.designsystem.component.FloatingActionButton
import com.xbot.kotogram.core.designsystem.component.LocalNavigationBar
import com.xbot.kotogram.core.designsystem.component.Text
import com.xbot.kotogram.core.designsystem.component.TopBar
import com.xbot.kotogram.core.designsystem.component.TopBarDefaults
import com.xbot.kotogram.core.designsystem.component.TopBarScrollBehavior
import com.xbot.kotogram.core.designsystem.component.rememberTopBarScrollBehavior
import com.xbot.kotogram.core.designsystem.component.topBarScrollSource
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.designsystem.style.rememberStyle
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.chatlist_story
import com.xbot.kotogram.core.resources.navigation_edit
import com.xbot.kotogram.core.resources.searchfield_search
import com.xbot.kotogram.core.resources.stringResource
import com.xbot.kotogram.core.resources.touchbarlabel_newchat
import io.xbot.tdlib.api.ChatList
import io.xbot.tdlib.api.ChatListArchive
import io.xbot.tdlib.api.ChatListMain
import kotlinx.coroutines.launch

@Composable
internal fun ChatListScreen(
    viewModel: ChatListViewModel,
    archive: Boolean,
    onSearchClick: (() -> Unit)?,
    onArchiveClick: () -> Unit,
    onChatClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lists = if (archive) [ChatListArchive] else state.tabs.map { it.chatList }.ifEmpty { [ChatListMain] }
    ChatListScreenContent(
        state = state,
        lists = lists,
        onAction = viewModel::onAction,
        onSearchClick = onSearchClick,
        modifier = modifier,
    ) { list, contentPadding ->
        ChatListPage(
            list = list,
            archive = state.archive.takeIf { list == ChatListMain },
            contentPadding = contentPadding,
            onArchiveClick = onArchiveClick,
            onChatClick = onChatClick,
        )
    }
}

// Adapted from ChatListUI's ChatListContainerNode: a page a list, swiped between under the folders' tabs.
@Composable
internal fun ChatListScreenContent(
    state: ChatListScreenState,
    lists: List<ChatList>,
    onAction: (ChatListScreenAction) -> Unit,
    onSearchClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    page: @Composable (list: ChatList, contentPadding: PaddingValues) -> Unit,
) {
    val style = rememberStyle(::ChatListScreenStyleScope, ChatListScreenStyle.Adaptive)
    val pagerState = rememberPagerState { lists.size }
    val bar = rememberTopBarScrollBehavior()
    val primaryInBar = TopBarDefaults.primaryActionInBar
    var scrolledForward by remember { mutableStateOf(false) }
    val scrollDirection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (consumed.y != 0f) scrolledForward = consumed.y < 0f
                return Offset.Zero
            }
        }
    }
    context(style) {
        Scaffold(
            modifier = modifier,
            topBar = {
                ChatListTopBar(
                    state = state,
                    showsTabs = lists.size > 1,
                    pagerState = pagerState,
                    primaryInBar = primaryInBar,
                    scrollBehavior = bar,
                    onAction = onAction,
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
                            visible = !scrolledForward,
                            alignment = Alignment.BottomEnd,
                        ),
                    )
                }
            },
            containerColor = KotogramTheme.colors.surface,
            // Hack: without the keyboard's inset, or the keyboard leaving as the search closes lays the rows out again on every frame.
            contentWindowInsets = WindowInsets.safeDrawing
                .union(LocalNavigationBar.current.insets)
                .exclude(WindowInsets.ime),
        ) { contentPadding ->
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize().topBarScrollSource(bar).nestedScroll(scrollDirection),
            ) { index ->
                lists.getOrNull(index)?.let { list -> page(list, contentPadding) }
            }
        }
    }
}

@Composable
context(style: ChatListScreenStyleScope)
private fun ChatListTopBar(
    state: ChatListScreenState,
    showsTabs: Boolean,
    pagerState: PagerState,
    primaryInBar: Boolean,
    scrollBehavior: TopBarScrollBehavior,
    onAction: (ChatListScreenAction) -> Unit,
    onSearchClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val searchLabel = stringResource(Res.string.searchfield_search)
    val storyLabel = stringResource(Res.string.chatlist_story)
    val composeLabel = stringResource(Res.string.touchbarlabel_newchat)
    TopBar(
        modifier = modifier,
        title = { ChatListTitle(state.connection) },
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
        if (showsTabs) {
            FolderTabs(
                tabs = state.tabs,
                pagerState = pagerState,
                customEmoji = state.customEmoji,
                onSelect = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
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

@PreviewKotogram
@Composable
private fun ChatListScreenPreview(@PreviewParameter(ChatListPageStateProvider::class) page: ChatListPageState) {
    ChatListScreenContent(
        state = ChatListScreenState(),
        lists = [ChatListMain],
        onAction = {},
        onSearchClick = {},
    ) { _, contentPadding ->
        ChatListPageContent(
            state = page,
            archive = null,
            contentPadding = contentPadding,
            onLoadMore = {},
            onArchiveClick = {},
            onChatClick = {},
        )
    }
}

private class ChatListPageStateProvider : PreviewParameterProvider<ChatListPageState> {
    override val values = sequenceOf(
        ChatListPageState(rows = SampleRows),
        ChatListPageState(isLoading = true),
        ChatListPageState(isComplete = true),
        ChatListPageState(loadFailed = true),
    )
}
