package com.xbot.kotogram.feature.chats.impl.screen.search

import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.PreviewKotogram
import com.xbot.kotogram.core.designsystem.component.ChatListItemSeparator
import com.xbot.kotogram.core.designsystem.component.LocalNavigationBar
import com.xbot.kotogram.core.designsystem.component.SearchField
import com.xbot.kotogram.core.designsystem.component.Text
import com.xbot.kotogram.core.designsystem.component.TopAppBar
import com.xbot.kotogram.core.designsystem.component.rememberTopAppBarScrollBehavior
import com.xbot.kotogram.core.designsystem.component.topAppBarScrollSource
import com.xbot.kotogram.core.designsystem.style.rememberStyle
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.quickswitcher_recently
import com.xbot.kotogram.core.resources.searchfield_search
import com.xbot.kotogram.core.resources.stringResource
import com.xbot.kotogram.feature.chats.impl.screen.list.ChatListScreenStyle
import com.xbot.kotogram.feature.chats.impl.screen.list.ChatListScreenStyleScope
import com.xbot.kotogram.feature.chats.impl.screen.list.ChatRow
import com.xbot.kotogram.feature.chats.impl.screen.list.SampleRows

@Composable
internal fun ChatSearchScreen(
    viewModel: ChatSearchViewModel,
    onClose: () -> Unit,
    onChatClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val hosted = LocalNavigationBar.current.search
    if (hosted != null) {
        LaunchedEffect(hosted, viewModel) {
            snapshotFlow { hosted.query.text.toString() }.collect { text ->
                if (viewModel.query.text.toString() != text) viewModel.query.setTextAndPlaceCursorAtEnd(text)
            }
        }
    }
    val focusManager = LocalFocusManager.current
    val leaving = LocalNavAnimatedContentScope.current.transition.targetState == EnterExitState.PostExit
    LaunchedEffect(leaving) {
        if (leaving) focusManager.clearFocus()
    }
    ChatSearchScreenContent(
        state = state,
        query = viewModel.query,
        showsField = hosted == null,
        onClose = onClose,
        onChatClick = { chatId ->
            viewModel.onAction(ChatSearchScreenAction.OnChatOpen(chatId))
            onChatClick(chatId)
        },
        modifier = modifier,
    )
}

@Composable
internal fun ChatSearchScreenContent(
    state: ChatSearchScreenState,
    query: TextFieldState,
    showsField: Boolean,
    onClose: () -> Unit,
    onChatClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val navigationBar = LocalNavigationBar.current
    val style = rememberStyle(::ChatSearchScreenStyleScope, ChatSearchScreenStyle.Adaptive)
    val rowStyle = rememberStyle(::ChatListScreenStyleScope, ChatListScreenStyle.Adaptive)
    val listState = rememberLazyListState()
    val bar = rememberTopAppBarScrollBehavior()
    val focusRequester = remember { FocusRequester() }
    var focusOnResume by rememberSaveable { mutableStateOf(true) }
    LifecycleResumeEffect(focusOnResume, showsField) {
        if (focusOnResume && showsField) {
            focusRequester.requestFocus()
            focusOnResume = false
        }
        onPauseOrDispose {}
    }
    context(style, rowStyle) {
        Scaffold(
            modifier = modifier,
            topBar = {
                if (!showsField) return@Scaffold
                TopAppBar(scrollBehavior = bar) {
                    SearchField(
                        state = query,
                        modifier = Modifier
                            .padding(style.fieldPadding)
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        placeholder = stringResource(Res.string.searchfield_search),
                        onCancel = onClose,
                    )
                }
            },
            containerColor = KotogramTheme.colors.surface,
            contentWindowInsets = WindowInsets.safeDrawing.union(navigationBar.insets),
        ) { contentPadding ->
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().topAppBarScrollSource(bar, listState),
                contentPadding = contentPadding,
            ) {
                if (state.isRecent && state.rows.isNotEmpty()) {
                    item(key = RECENT_KEY, contentType = RECENT_KEY) {
                        SectionHeader(stringResource(Res.string.quickswitcher_recently))
                    }
                }
                itemsIndexed(
                    items = state.rows,
                    key = { _, row -> row.chatId },
                    contentType = { _, _ -> CHAT_CONTENT_TYPE },
                ) { index, row ->
                    ChatRow(
                        row = row,
                        customEmoji = state.customEmoji,
                        separator = if (index == state.rows.lastIndex) {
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
    }
}

@Composable
context(style: ChatSearchScreenStyleScope)
private fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier.padding(SectionHeaderPadding),
        style = style.sectionHeaderTextStyle,
    )
}

@PreviewKotogram
@Composable
private fun ChatSearchScreenPreview(
    @PreviewParameter(ChatSearchScreenStateProvider::class) state: ChatSearchScreenState,
) {
    ChatSearchScreenContent(
        state = state,
        query = rememberTextFieldState(),
        showsField = true,
        onClose = {},
        onChatClick = {},
    )
}

private class ChatSearchScreenStateProvider : PreviewParameterProvider<ChatSearchScreenState> {
    override val values = sequenceOf(
        ChatSearchScreenState(rows = SampleRows.take(RECENT_SAMPLES)),
        ChatSearchScreenState(rows = SampleRows, isRecent = false),
        ChatSearchScreenState(),
    )
}

private val SectionHeaderPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
private const val RECENT_KEY = "recent"
private const val CHAT_CONTENT_TYPE = "chat"
private const val RECENT_SAMPLES = 3
