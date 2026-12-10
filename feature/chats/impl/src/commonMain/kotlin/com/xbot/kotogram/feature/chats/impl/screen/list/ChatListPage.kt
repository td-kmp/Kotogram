package com.xbot.kotogram.feature.chats.impl.screen.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import com.xbot.kotogram.core.designsystem.component.ChatListItemSeparator
import com.xbot.kotogram.core.designsystem.component.ProgressIndicator
import com.xbot.kotogram.core.designsystem.component.Text
import com.xbot.kotogram.core.designsystem.style.rememberStyle
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.annotatedStringResource
import com.xbot.kotogram.core.resources.chatlist_emptytext
import com.xbot.kotogram.core.resources.error_anerror
import com.xbot.kotogram.core.resources.stringResource
import com.xbot.kotogram.core.telegram.messages.ArchiveSummary
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import io.xbot.tdlib.api.ChatList
import io.xbot.tdlib.api.Sticker
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

@Composable
internal fun ChatListPage(
    list: ChatList,
    listState: LazyListState,
    archive: ArchiveSummary?,
    contentPadding: PaddingValues,
    onArchiveClick: () -> Unit,
    onChatClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChatListPageViewModel =
        assistedMetroViewModel<ChatListPageViewModel, ChatListPageViewModel.Factory>(key = list.toString()) {
            create(list)
        },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ChatListPageContent(
        state = state,
        archive = archive,
        contentPadding = contentPadding,
        onLoadMore = { viewModel.loadMore() },
        onArchiveClick = onArchiveClick,
        onChatClick = onChatClick,
        modifier = modifier,
        listState = listState,
    )
}

@Composable
internal fun ChatListPageContent(
    state: ChatListPageState,
    archive: ArchiveSummary?,
    contentPadding: PaddingValues,
    onLoadMore: () -> Unit,
    onArchiveClick: () -> Unit,
    onChatClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val style = rememberStyle(::ChatListScreenStyleScope, ChatListScreenStyle.Adaptive)
    context(style) {
        Box(modifier.fillMaxSize()) {
            ChatList(
                rows = state.rows,
                archive = archive,
                customEmoji = state.customEmoji,
                listState = listState,
                contentPadding = contentPadding,
                onLoadMore = onLoadMore,
                onArchiveClick = onArchiveClick,
                onChatClick = onChatClick,
                modifier = Modifier.fillMaxSize(),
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
    val start = remember(listState) { ListStart() }
    val firstKey: Any? = if (archive != null) ARCHIVE_KEY else rows.firstOrNull()?.chatId
    SideEffect { start.keep(listState, firstKey) }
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
                onClick = dropUnlessResumed { onChatClick(row.chatId) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

// Adapted from LazyListState.requestScrollToItem: rows that arrive above the first while the list stands at its start stay in view, where the first visible key would keep its place.
private class ListStart {
    private var firstKey: Any? = null

    fun keep(
        state: LazyListState,
        key: Any?,
    ) {
        if (key == firstKey) return
        firstKey = key
        if (!state.canScrollBackward) state.requestScrollToItem(0)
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

private const val END_THRESHOLD = 10
private const val ARCHIVE_KEY = "archive"
private const val CHAT_CONTENT_TYPE = "chat"
