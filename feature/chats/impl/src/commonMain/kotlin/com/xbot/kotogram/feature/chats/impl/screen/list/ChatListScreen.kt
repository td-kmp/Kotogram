package com.xbot.kotogram.feature.chats.impl.screen.list

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.PreviewKotogram
import com.xbot.kotogram.core.designsystem.component.Avatar
import com.xbot.kotogram.core.designsystem.component.FloatingActionButton
import com.xbot.kotogram.core.designsystem.component.LocalNavigationBar
import com.xbot.kotogram.core.designsystem.component.StoryPeer
import com.xbot.kotogram.core.designsystem.component.StoryPeerList
import com.xbot.kotogram.core.designsystem.component.StoryPeerListState
import com.xbot.kotogram.core.designsystem.component.StoryRing
import com.xbot.kotogram.core.designsystem.component.TopAppBar
import com.xbot.kotogram.core.designsystem.component.TopAppBarDefaults
import com.xbot.kotogram.core.designsystem.component.TopAppBarItem
import com.xbot.kotogram.core.designsystem.component.TopAppBarScrollBehavior
import com.xbot.kotogram.core.designsystem.component.navigationBarScrollSource
import com.xbot.kotogram.core.designsystem.component.rememberStoryPeerListState
import com.xbot.kotogram.core.designsystem.component.rememberTopAppBarScrollBehavior
import com.xbot.kotogram.core.designsystem.component.storyPeerListScrollSource
import com.xbot.kotogram.core.designsystem.component.topAppBarScrollSource
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.designsystem.style.rememberStyle
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.chatlist_story
import com.xbot.kotogram.core.resources.gallery_pagecontroller_live
import com.xbot.kotogram.core.resources.navigation_edit
import com.xbot.kotogram.core.resources.searchfield_search
import com.xbot.kotogram.core.resources.storylist_mystory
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
    ) { list, listState, contentPadding ->
        ChatListPage(
            list = list,
            listState = listState,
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
    page: @Composable (list: ChatList, listState: LazyListState, contentPadding: PaddingValues) -> Unit,
) {
    val style = rememberStyle(::ChatListScreenStyleScope, ChatListScreenStyle.Adaptive)
    val pagerState = rememberPagerState { lists.size }
    val listStates = lists.associateWith { list -> key(list) { rememberLazyListState() } }
    val currentList = listStates.getValue(lists[pagerState.currentPage.coerceIn(lists.indices)])
    val bar = rememberTopAppBarScrollBehavior()
    val stories = rememberStoryPeerListState()
    val primaryInBar = TopAppBarDefaults.primaryActionInBar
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
                    stories = stories,
                    onAction = onAction,
                    onSearchClick = onSearchClick,
                )
            },
            floatingActionButton = {
                if (!primaryInBar) {
                    FloatingActionButton(
                        icon = KotogramIcons.EditFilled,
                        contentDescription = stringResource(Res.string.touchbarlabel_newchat),
                        onClick = { onAction(ChatListScreenAction.OnComposeClick) },
                        modifier = Modifier.animateFloatingActionButton(
                            visible = !currentList.lastScrolledForward,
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
                modifier = Modifier
                    .fillMaxSize()
                    .topAppBarScrollSource(bar, currentList)
                    .navigationBarScrollSource(currentList)
                    .storyPeerListScrollSource(stories),
            ) { index ->
                lists.getOrNull(index)?.let { list -> page(list, listStates.getValue(list), contentPadding) }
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
    scrollBehavior: TopAppBarScrollBehavior,
    stories: StoryPeerListState,
    onAction: (ChatListScreenAction) -> Unit,
    onSearchClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val myStoryLabel = stringResource(Res.string.storylist_mystory)
    val liveLabel = stringResource(Res.string.gallery_pagecontroller_live)
    val rows = remember(state.stories) { state.stories.associateBy { it.chatId } }
    val peers = remember(state.stories, myStoryLabel, liveLabel) {
        state.stories.map { row ->
            StoryPeer(
                key = row.chatId,
                title = row.title ?: myStoryLabel,
                stories = row.stories?.ring(liveLabel),
                canAdd = row.title == null,
            )
        }
    }
    val editLabel = stringResource(Res.string.navigation_edit)
    val searchLabel = stringResource(Res.string.searchfield_search)
    val storyLabel = stringResource(Res.string.chatlist_story)
    val composeLabel = stringResource(Res.string.touchbarlabel_newchat)
    TopAppBar(
        modifier = modifier,
        title = { ChatListTitle(state.connection, peers, stories) },
        navigationIcon = if (TopAppBarDefaults.editInBar) {
            TopAppBarItem(editLabel) { onAction(ChatListScreenAction.OnEditClick) }
        } else {
            null
        },
        actions = listOfNotNull(
            onSearchClick?.let { TopAppBarItem(searchLabel, KotogramIcons.Search, onClick = it) },
            TopAppBarItem(storyLabel, KotogramIcons.NewStory) { onAction(ChatListScreenAction.OnNewStoryClick) },
            if (primaryInBar) {
                TopAppBarItem(composeLabel, KotogramIcons.Compose, prominent = true) {
                    onAction(ChatListScreenAction.OnComposeClick)
                }
            } else {
                null
            },
        ),
        scrollBehavior = scrollBehavior,
        style = style.barStyle,
    ) {
        if (peers.isNotEmpty()) {
            StoryPeerList(
                peers = peers,
                state = stories,
                onClick = { peer -> onAction(ChatListScreenAction.OnStoryClick(peer.key as Long)) },
            ) { peer -> rows[peer.key]?.let { StoryPeerAvatar(it) } }
        }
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
private fun StoryPeerAvatar(row: StoryPeerRow) {
    Avatar(
        photo = row.avatar.photo,
        letters = row.avatar.letters,
        colorIndex = row.avatar.colorIndex,
        thumbnail = row.avatar.thumbnail,
        modifier = Modifier.fillMaxSize(),
    )
}

private fun StoriesModel.ring(liveLabel: String): StoryRing = when (this) {
    is StoriesModel.Stories -> StoryRing.Stories(total, unseen, closeFriends)
    StoriesModel.Live -> StoryRing.Live(liveLabel)
}

@PreviewKotogram
@Composable
private fun ChatListScreenPreview(@PreviewParameter(ChatListPageStateProvider::class) page: ChatListPageState) {
    ChatListScreenContent(
        state = ChatListScreenState(),
        lists = [ChatListMain],
        onAction = {},
        onSearchClick = {},
    ) { _, listState, contentPadding ->
        ChatListPageContent(
            state = page,
            archive = null,
            contentPadding = contentPadding,
            onLoadMore = {},
            onArchiveClick = {},
            onChatClick = {},
            listState = listState,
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
