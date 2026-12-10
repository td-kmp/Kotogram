package com.xbot.kotogram.catalog.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.catalog.model.CatalogExample
import com.xbot.kotogram.catalog.model.CatalogPage
import com.xbot.kotogram.catalog.model.CatalogSection
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.component.ListItem
import com.xbot.kotogram.core.designsystem.component.SearchField
import com.xbot.kotogram.core.designsystem.component.Text
import com.xbot.kotogram.core.designsystem.component.TopAppBar
import com.xbot.kotogram.core.designsystem.component.TopAppBarItem
import com.xbot.kotogram.core.designsystem.component.TopAppBarStyle
import com.xbot.kotogram.core.designsystem.component.rememberTopAppBarScrollBehavior
import com.xbot.kotogram.core.designsystem.component.topAppBarScrollSource
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons

internal val TopAppBarPage = CatalogPage(
    id = "top-bar",
    section = CatalogSection.Components,
    name = "TopAppBar",
    description = "A title between a navigation item and actions, and under that row whatever the screen puts " +
        "there: a search field, tabs. Items are data, not composables, so each platform shows them its own way: " +
        "Material 3's top app bar draws icon buttons; on iOS they are a UINavigationBar's bar button items, which " +
        "iOS 26 puts in glass, the plain ones in one capsule and the prominent one in its own; on the Mac the plain " +
        "ones share a capsule of AppKit's glass. Behind the bar is the scroll edge effect of iOS 27: what scrolls " +
        "beneath is blurred, tinted with the screen's colour and closed by a hairline. An element marked " +
        "collapsible folds away as the content scrolls.",
    examples = [
        CatalogExample("Content scrolls under the bar") {
            ScrolledUnder()
        },
        CatalogExample("A search field under the row") {
            TopAppBar(
                title = { Text("Chats") },
                modifier = Modifier.fillMaxWidth(),
                actions = [
                    TopAppBarItem("New story", KotogramIcons.NewStory) {},
                    TopAppBarItem("New message", KotogramIcons.Compose, prominent = true) {},
                ],
            ) {
                SearchField(
                    state = rememberTextFieldState(),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
                    placeholder = "Search",
                )
            }
        },
        CatalogExample("Sheet: close and title") {
            TopAppBar(
                title = { Text("Country") },
                modifier = Modifier.fillMaxWidth(),
                navigationIcon = TopAppBarItem("Close", KotogramIcons.Cross) {},
            )
        },
        CatalogExample("Screen: back, title and actions") {
            TopAppBar(
                title = { Text("Contacts") },
                modifier = Modifier.fillMaxWidth(),
                navigationIcon = TopAppBarItem("Back", KotogramIcons.Back) {},
                actions = [
                    TopAppBarItem("Search", KotogramIcons.Search) {},
                    TopAppBarItem("More", KotogramIcons.More) {},
                ],
            )
        },
        CatalogExample("Chat: title and status") {
            TopAppBar(
                title = { Text("Grace Hopper") },
                subtitle = { Text("last seen recently") },
                modifier = Modifier.fillMaxWidth(),
                navigationIcon = TopAppBarItem("Back", KotogramIcons.Back) {},
                actions = [TopAppBarItem("More", KotogramIcons.More) {}],
            )
        },
        CatalogExample("Title at the start, as on Android") {
            TopAppBar(
                title = { Text("Contacts") },
                modifier = Modifier.fillMaxWidth(),
                navigationIcon = TopAppBarItem("Back", KotogramIcons.Back) {},
                actions = [TopAppBarItem("Search", KotogramIcons.Search) {}],
                style = TopAppBarStyle { centeredTitle(false) },
            )
        },
        CatalogExample("A long title") {
            TopAppBar(
                title = {
                    Text(
                        text = "A title long enough to be cut short before the actions",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                navigationIcon = TopAppBarItem("Back", KotogramIcons.Back) {},
                actions = [TopAppBarItem("More", KotogramIcons.More) {}],
            )
        },
    ],
)

@Composable
private fun ScrolledUnder() {
    val state = rememberLazyListState()
    val behavior = rememberTopAppBarScrollBehavior()
    var barHeight by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    Box(Modifier.fillMaxWidth().height(SCROLLED_HEIGHT).background(KotogramTheme.colors.surface)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().topAppBarScrollSource(behavior, state),
            state = state,
            contentPadding = PaddingValues(top = barHeight),
        ) {
            items(SCROLLED_ROWS) { index ->
                ListItem(headlineContent = { Text("Row ${index + 1}") }, modifier = Modifier.fillMaxWidth())
            }
        }
        TopAppBar(
            title = { Text("Chats") },
            modifier = Modifier.fillMaxWidth().onSizeChanged { barHeight = with(density) { it.height.toDp() } },
            windowInsets = WindowInsets(),
            scrollBehavior = behavior,
        )
    }
}

private val SCROLLED_HEIGHT = 240.dp
private const val SCROLLED_ROWS = 30
