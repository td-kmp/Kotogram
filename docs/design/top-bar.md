# The top bar

The design of 2026-11-13 (evening, second Mac) that replaces the WIP `SearchScaffold` (`af04135`); the review that led
here is [review-ktg-9.md](../review-ktg-9.md). The developer settled that evening: Material 3's `Scaffold` is the glue;
`TopBar` has a `content` slot instead of `search` and `accessory` parameters; the blur is the bar's background; the bar
follows scrolling through nested scroll; the search is a route of its own, its field moving between the two routes, with
the shared transition scope handed down through a `CompositionLocal` as AnilibriaRefresh does. `:prototype` built all of
it first (§3). Since 2026-11-14 it is in the design system and in the chat list, uncommitted; §4 says how far. [U]
marks what wasn't checked in a source; "own design" marks what no platform or library prescribes.

On 2026-12-02 the developer dropped the morph between the list's bar and the search's ("я понял что мы не можем это
реализовать нормально"): the search is a plain route again, opened by a bar action (§2.2), and the navigation bar with
the platform's own search is being designed ([handoff](../handoff.md)).

On 2026-12-10 the bar became `TopAppBar` with Calf's public API (§2.1): its navigation and actions are items, one list
for every platform (the developer's pick), shown on iOS by a real `UINavigationBar` and on the Mac by a capsule of
AppKit's glass; the bottom slot, the edge effect and the fold stay in it.

## 1. How the platforms build it

| | iOS (UIKit, SwiftUI) | macOS (AppKit, SwiftUI) | Android (Material 3 for Compose) |
|---|---|---|---|
| Who draws the bar | the navigation controller's `UINavigationBar` | the window: its title bar and `NSToolbar` | the screen: `TopAppBar` in `Scaffold(topBar = …)` |
| What a screen gives it | `UINavigationItem`: title, subtitle (iOS 26), leading and trailing `UIBarButtonItem`s, `searchController`; SwiftUI `.navigationTitle`, `.toolbar { ToolbarItem(placement:) }` | toolbar items, the window's title and subtitle; SwiftUI `.toolbar`, `.navigationTitle` | `TopAppBar(title, subtitle, navigationIcon, actions)` |
| Actions | items, not views; plain ones share one glass background, a `.prominent` one gets its own [U] | `NSToolbarItem`s, `style = .prominent` on macOS 26 [U] | `AppBarRow { clickableItem(onClick, icon, label) }`: a builder of items that overflow into a menu |
| Search | §2.2 | §2.2 | §2.2 |
| A bar under the bar (folders) | SwiftUI `safeAreaBar`: a safe-area inset that extends the scroll edge effect | split view item accessories (`topAlignedAccessoryViewControllers`, macOS 26), `NSTitlebarAccessoryViewController` | tabs under the `TopAppBar`, in the same `topBar` slot |
| Content | fills the screen, scrolls under the bar, gets its height as safe area (`adjustedContentInset`) | `fullSizeContentView`: content under the toolbar, `safeAreaInsets`, `automaticallyAdjustsContentInsets` | `Scaffold` places the body under the bar and hands it `innerPadding` |
| Link to scrolling | `setContentScrollView(_:for:)`; the edge effect is the scroll view's (`UIScrollView.topEdgeEffect`, `.soft` or `.hard`) | the scroll edge effect under the toolbar | `TopAppBarScrollBehavior` (`pinned`, `enterAlways`, `exitUntilCollapsed`): a `nestedScrollConnection` on the content, a `TopAppBarState` the bar reads |
| Primary action | one prominent bar item at the trailing edge (HIG) | the same, also as a menu bar command (HIG) | a FAB outside the bar: `Scaffold`'s slot, `Modifier.animateFloatingActionButton` |
| The window's title band | none | with a unified toolbar the toolbar's row is the title bar, items after the traffic lights | desktop windowing: an app may draw in `WindowInsets.captionBar` and keep clear of the system's controls [U] |

What they agree on:

1. **The bar is its own component.** The screen says what it has (a title, actions, "searchable", an accessory); the
   platform decides where each goes and how it looks.
2. **The bar doesn't own the content.** The content fills the screen, scrolls under the bar and gets the bar's height
   as an inset.
3. **One narrow link to scrolling:** a scroll view or a scroll behavior, never a list's item indices. A fold settles
   when the scroll ends.
4. **What hangs under the bar is part of the bar.** The edge effect covers it, and presses on it never reach the
   content.
5. **The primary action follows the platform's convention:** a prominent bar item on Apple, a FAB outside the bar on
   Material.

## 2. The structure

```
feature:chats:impl                                   core:designsystem:components
ChatListRoute: ChatListScreen                        TopAppBar ← LocalTopAppBarOverride (Material | Apple | iOS)
└─ Scaffold (Material 3, glue only)                  ├─ title · navigationIcon · actions (TopAppBarItem) · content
   ├─ topBar = TopAppBar(actions = […], …) {         ├─ background: the scroll edge effect, drawn with Haze
   │     FolderTabs(…)                               ├─ TopAppBarContentScope: Modifier.collapsible()
   │  }                                              └─ TopAppBarScrollBehavior: M3's TopAppBarState + nested scroll
   ├─ floatingActionButton = FAB (Material)          SearchField(onCancel)
   └─ content = ChatList(innerPadding)
ChatSearchRoute: ChatSearchScreen                    shared: RootNavigation
└─ Scaffold                                          NavDisplay
   ├─ topBar = TopAppBar { SearchField(onCancel) }
   └─ content = results(innerPadding)
```

### 2.1 The API

```kotlin
@Composable
fun TopAppBar(
    modifier: Modifier = Modifier,
    title: (@Composable () -> Unit)? = null,
    subtitle: (@Composable () -> Unit)? = null,
    navigationIcon: TopAppBarItem? = null,
    actions: List<TopAppBarItem> = [],
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    style: TopAppBarStyle = TopAppBarStyle,
    content: @Composable TopAppBarContentScope.() -> Unit = {},
)

@Immutable
class TopAppBarItem(
    val label: String,
    val icon: ImageVector? = null,
    val enabled: Boolean = true,
    val prominent: Boolean = false,
    val onClick: () -> Unit,
)

sealed interface TopAppBarContentScope {
    fun Modifier.collapsible(): Modifier
}

@Stable
class TopAppBarScrollBehavior internal constructor(…) {
    val collapsedFraction: Float
}

@Composable
fun rememberTopAppBarScrollBehavior(): TopAppBarScrollBehavior

fun Modifier.topAppBarScrollSource(behavior: TopAppBarScrollBehavior, content: ScrollableState): Modifier

object TopAppBarDefaults {
    val windowInsets: WindowInsets
    val primaryActionInBar: Boolean
    val editInBar: Boolean
}
```

- **The parameters are Calf's `AdaptiveTopBar`'s and Material 3's `TopAppBar`'s** (`modifier`, `title`,
  `navigationIcon`, `actions`, `windowInsets`, `scrollBehavior`), but `navigationIcon` and `actions` are items, as
  Calf's `iosLeadingItems` and `iosTrailingItems` (`UIKitUIBarButtonItem`): one description for every platform, which
  a native bar can show and a look can group. An item has a label (the text of an item without an icon, else its
  accessibility label), an icon, `enabled`, and `prominent`: iOS 26's and macOS 26's prominent bar item (M3 has none).
- **How each look shows the items:**
  - Material: an `IconButton` each, the prominent one filled; an item without an icon is a `TextButton`.
  - iOS (`SystemTopAppBarOverride`): a `UINavigationBar` of the controller hosting Compose, added to its view as Calf
    adds its own, its frame following the row. The items are `UIBarButtonItem`s, which iOS 26 draws in glass: the
    plain ones share one capsule and a prominent one (`UIBarButtonItemStyleProminent`, tinted with the accent) has its
    own. The bar is clear (`configureWithTransparentBackground`), so the edge effect under it stays Compose's. The
    title stays Compose too: the navigation item's `titleView` is an empty view whose intrinsic size is
    `UILayoutFittingExpandedSize`, so UIKit gives it the room between the items; the title is centred on the bar
    within that room, as UIKit keeps its own, and touches there go through to Compose. Own design, after Calf and our
    `SystemTabBar`; its trade-off is UIKit's: the bar lies over the Compose scene, so Compose can't draw over it.
  - macOS (`MacTopAppBarActionsOverride`): the plain items share one capsule of AppKit's glass (`MacGlassButtonGroup`:
    an `NSGlassEffectView` with borderless buttons, after macOS 26's toolbar item groups), the prominent one is a
    `GlassIconButton`. Own design; not yet compared with a toolbar group by pixels.
  - Apple without native views (tests, the catalog's touch look): the same grouping drawn in Compose.
  - The option picker, UIKit's table on every touch platform, keeps a glass close button in Material's bar (an
    internal `glassItems`).
- **`content`** is whatever lies under the title row: the folders, a search field, a banner. In its scope
  `Modifier.collapsible()` makes an element fold away with the scroll and the rest stays, as Material Components'
  `AppBarLayout` children with and without scroll flags. The bar knows nothing about search. A bar with no title,
  navigation and actions has no row at all: the search's screen is `TopAppBar { SearchField(…) }`.
- **The background is the bar's own first layer:** the scroll edge effect measured from UIKit
  ([research](../research/scroll-edge-effect.md)), on every look, shown while content is under the bar.
- **The bar takes presses:** `pointerInput(Unit) {}`, as M3's `Surface` does (`Surface.kt:130`), so a press on its
  empty part doesn't reach the row scrolled under it. In a desktop window's band it is also Nucleus's
  `Modifier.windowDragArea()` (drag, double click to zoom).
- **Presses on native views in the band (macOS):** Nucleus puts `NucleusTaoPassthroughView` into `NSTitlebarView` over
  the whole band and hands its presses to Compose, so an overlay `NativeView` under the title bar got the hover but no
  press ([macos-title-bar.md](../research/macos-title-bar.md) §3). Since 2026-12-10 our overlays (`OverlayButton`,
  `MacGlassButtonGroup`) move their Nucleus clip view above the title bar's container when they enter a window
  (`NSView.raiseOverTitlebar`). A probe window with Nucleus's title bar setup but without the pass-through view
  hit the button in either order, so the pass-through view is what took the press. Not yet pressed by hand.
- **`windowInsets`:** `TopAppBarDefaults.windowInsets` is `WindowInsets.safeDrawing`'s top and sides, which puts the
  row where UIKit puts its own on an iPhone. In a desktop window with a title band (§2.5) it is the band: the row takes
  the band's height and lies between the window's controls, and what is under the row keeps the window's width. A bar
  in a sheet passes its own insets, as `OptionPicker` does.
- **`style`** keeps what a theme, a form factor or a caller changes: colours (the container, the content, the action
  capsule), the title's typography role, the row's height and side padding, the centred title. Which parts exist and
  where they go is the override's and the screen's.
- **`TopAppBarDefaults.primaryActionInBar` and `editInBar`** are the platform's conventions a screen needs to lay
  itself out (§2.4, §5). On Material the primary action is a FAB that hides while the list last scrolled forward
  (`ScrollableState.lastScrolledForward`, the list's own state; it was a nested-scroll connection of ours).
- **Icons:** the bar's and the FAB's are Telegram for iOS's `Chat List` assets (`ComposeIcon`, `AddStoryIcon`,
  `SearchIcon`), converted from their PDFs and moved 3 points onto the 24 grid. At 3× they differ from CoreGraphics'
  rendering of the PDFs by 0.4 to 0.8 of 255 on average, antialiasing at the edges; the hand-drawn ones they replace
  differed by 44 to 58. The small loupe of the search field is `Loupe` now. On the Mac the glass buttons and the
  capsule draw the icon at the iPhone's proportion, 24 in 44 (19.6 in the band's 36, 17.5 in a 32), and the icon keeps
  its 1.33 lines at that size (`IconPainter`, below). Android's FAB is Material's `edit`, filled, as Telegram X's.
- **Lines keep their width at any size** (the developer's call, "как Material Symbols"): `Icon`, `IconButton` and
  the native buttons' bitmaps draw through `rememberIconPainter`, which draws a stroke at the width it has at the icon's
  own size; a line Telegram's PDFs carry as an outline is marked `lineFill`, and the painter thickens it by the width it
  lost (thins it by the width it gained). At its own size it draws what Compose's `VectorPainter` draws
  (`IconPainterTest`). Solid fills scale as before.
- **The list's title animates its status** as Telegram for iOS's `StoryPeerListComponent` does (the title with the
  stories; `ChatListTitleView` without them changes it at once): the old text fades out shrinking to 0.3 at its leading
  edge while the new one grows from there, the indicator grows from 0.1, in 0.25 s on `listViewAnimationCurveSystem`
  (its fallback bezier 0.23, 1, 0.32, 1). On iOS and the Mac the indicator is a native view, which Compose's fade and
  scale don't reach: it leaves at the end (open).

### 2.1.1 Stories

Since 2026-12-11 the chat list's bar shows the stories as Telegram for iOS does (the developer's picks, asked with
options: pulled open as on iOS, the same past the top on the desktop, a tap does nothing until there is a viewer, the
account's own item always first).

- **Data:** the account's own item, then `StoryListRepository.activeStories(StoryListMain)`, each with its chat from
  `PeerRepository.chat` (`ChatListViewModel.stories()`, after TelegramCore's `StorySubscriptionsContext`). The ring is
  the rows' (`ChatActiveStories.storiesModel()`).
- **The component** is `StoryPeerList` with `StoryPeerListState` and `StoryPeerListTitleSlot`, after
  `StoryPeerListComponent` and `ChatListNavigationBar`: one band under the title row, 96 high when open, whose items
  (60 by 77, 14 apart, avatars of 52) move to their folded places before the title (the first three, 24 wide, 14
  apart) as it closes; the title keeps their room in `StoryPeerListTitleSlot`, which a status hides. The band opens as
  the list is pulled down at its start (`Modifier.storyPeerListScrollSource`), stays open past 65 points and closes
  again above 61, with a haptic tick each way, and settles on release (on the desktop when the wheel rests). The
  desktop's look is smaller (76, 48 by 62, 42, 20 and 11). Own design in how it is split: Telegram draws the title and
  the stories as one component.
- **Not done:** the stories' viewer, the hidden stories in the archive, the band's stretch past its height.

### 2.2 Search

**Since 2026-12-02 the search is a plain route.** The morph between the list's bar and the search's (two `sharedBounds`
pairs, `SearchBarPlaceholder`, `SearchField`'s `expansion`, the backdrop's fades, the glass field's choreography) is
removed at the developer's word. The tree that had it is `refs/snapshots/ktg-9-before-native-nav`, and the hand-made
transition before it `refs/snapshots/ktg-9-before-refactor`; what the references do, what was tried and what was
measured is in those trees' copies of this section.

- **`ChatSearchRoute`** is an entry pushed over `ChatListRoute` with the platform's own transition, opened by a search
  item among the list bar's actions. Its screen is a `Scaffold` with `TopAppBar { SearchField(onCancel = …) }` and the
  results. `ChatSearchViewModel` (Orbit) is resolved with `koinViewModel()` inside the entry. With an empty query it
  shows the chats found lately (`searchRecentlyFoundChats`); with a query, after 300 ms of rest, the chats TDLib knows
  (`searchChats`) and then the server's (`searchChatsOnServer`); a chat opened from it is added to the recent ones
  (`addRecentlyFoundChat`). The rows come from `ChatRepository.chats(ids)` through `ChatListRowMapper` and `ChatRow`,
  so they stay live. The query is the ViewModel's `TextFieldState`, saved through its `SavedStateHandle`.
- **The field is the design system's `SearchField`** with `onCancel`: Back in the field's leading slot on Material,
  the glass close button beside the capsule on iOS 26, each calling it instead of clearing the field.
- **Focus:** the screen requests focus for the field the first time it resumes (Nav3 resumes an entry once its
  transition has settled), not after a return from a chat, and clears it when its entry starts to leave (target
  `PostExit`), so the keyboard goes with the first frames of a close or of a chat's push.
- **Next, being designed (2026-12-02):** a navigation bar on every platform as a Navigation 3 scene decorator
  (`SceneDecoratorStrategy`, 1.2; Google's `navscenedecorator` recipe), with the platform's own search where it has
  one: UIKit's search tab in the tab bar on the iPhone and the iPad, a field on top of the sidebar on the desktop
  (Compose's, §2.6), and
  on Android this bar action. The search stays a node of the graph on every platform. The developer wants a prototype
  first; status in [handoff](../handoff.md).
- **Not checked:** this state was analysed in the IDE only, never built or run.

### 2.3 `TopAppBarScrollBehavior`

- It holds M3's `TopAppBarScrollBehavior` from `TopAppBarDefaults.exitUntilCollapsedScrollBehavior()` on a
  `rememberTopAppBarState(initialHeightOffsetLimit = 0f)`: `heightOffset`, `heightOffsetLimit`, and the snap and fling
  settling over nested scroll, for any scrollable.
- `collapsible()` writes `heightOffsetLimit` as minus the element's measured height while measuring, as M3's
  `TopAppBar` writes its own, and folds the element by `heightOffset` with a fade. A bar with nothing collapsible
  never folds.
- "Content under the bar", which shows the blur (since 2026-12-10, [research](../research/scroll-edge-effect.md)): the
  list's real `canScrollBackward`, linked by `Modifier.topAppBarScrollSource(behavior, list)` as UIKit's
  `setContentScrollView(_:for:)`. It used to be the nested-scroll offset, which programmatic scrolls, key anchoring
  and pagers got wrong. At rest the bar shows its `containerColor`, which the caller sets to `Transparent` or the
  screen's background, as M3's `containerColor`. The effect plays M3's `scrolledContainerColor`: one modifier,
  `scrollEdgeEffect`, fading in over 200 ms through Haze's alpha. Its look comes from the theme, so the style has no
  `edge*` values.
- The content's side stays one modifier: `Modifier.topAppBarScrollSource(behavior, list)` is `nestedScroll(connection)`,
  `hazeSource` and the list's link.

### 2.4 The screen

```kotlin
val listState = rememberLazyListState()
val bar = rememberTopAppBarScrollBehavior()
val primaryInBar = TopAppBarDefaults.primaryActionInBar
Scaffold(
    topBar = {
        TopAppBar(
            title = { ChatListTitle(state.connection) },
            navigationIcon = if (TopAppBarDefaults.editInBar) TopAppBarItem(editLabel, onClick = onEdit) else null,
            actions = listOfNotNull(
                onSearchClick?.let { TopAppBarItem(searchLabel, KotogramIcons.Search, onClick = it) },
                TopAppBarItem(storyLabel, KotogramIcons.NewStory, onClick = onNewStory),
                if (primaryInBar) TopAppBarItem(newChatLabel, KotogramIcons.Compose, prominent = true, onClick = onCompose) else null,
            ),
            scrollBehavior = bar,
            style = style.barStyle,
        ) {
            if (state.tabs.size > 1) FolderTabs(state.tabs, …)
        }
    },
    floatingActionButton = {
        if (!primaryInBar) {
            FloatingActionButton(
                KotogramIcons.Compose, newChatLabel, onCompose,
                Modifier.animateFloatingActionButton(!listState.lastScrolledForward, Alignment.BottomEnd),
            )
        }
    },
    contentWindowInsets = WindowInsets.safeDrawing,
) { padding ->
    LazyColumn(Modifier.fillMaxSize().topAppBarScrollSource(bar, listState), listState, padding) { … }
}
```

- **`Scaffold`** is Compose's counterpart of the navigation controller's safe area: it measures the bar first, places
  the content under it, feeds the content one `PaddingValues` backed by state so a change doesn't recompose it
  (`Scaffold.kt:145`), and puts the FAB above the navigation bar inside the side insets, mirrored in RTL. It knows
  nothing about chats, and the auth screens already use it. `OptionPicker` and the catalog's `ScrolledUnder` still lay
  themselves out with `onSizeChanged { barHeight = … }`, which lays the first frame out without the bar (§4).
- **`primaryActionInBar` and `editInBar` are platform conventions**, and `currentPlatform` is
  `@InternalDesignSystemApi`. Own design: the design system publishes them as facts, as `mediaQueryInfo()` publishes
  the form factor; for now on `TopAppBarDefaults` (§5). The primary action is a bar item on Apple and on laptops and a
  FAB on Material touch screens; Edit exists on Apple's touch screens (Android selects by long press, the Mac by
  pointer). The screen decides with them; no component hides itself.
- **The screen's style** (`ChatListScreenStyle`) holds the bar's own: 16 at the sides, and on a laptop a title at the
  start; and Edit's pill.

### 2.5 The desktop window's title band

- `KotogramWindowScaffold` drops `WindowScaffold`'s top padding, and `WindowInsets.safeDrawing` is 0 on the desktop
  because Nucleus reports the band as 0 on purpose: CMP would shift every popup by it
  (`TaoComposeSceneHost.kt:485`). So every screen starts at the window's top, under the band.
- **What the bar does there now:** `TopAppBarDefaults.windowInsets` is the band (`WindowBandInsets`, from Nucleus's
  `LocalWindowChromeInsets` through `platform/windowChrome()`). The row takes the band's height and is inset by the
  window's controls, with AppKit's toolbar numbers measured for the WIP scaffold
  ([macos-title-bar.md](../research/macos-title-bar.md) §2): buttons of 36 with no touch target around them, 8 apart
  and 8 from the edge, the title 20 after the controls. What is under the row keeps the window's width; a bar without a
  row (the search's) is inset whole. `TopBarWindowBandTest` holds the numbers with a band of its own making. The band
  drags the window (`windowDragArea`).
- **Still to do**, own design on Nav3's extension points: a `NavEntryDecorator` beside the two in `RootNavigation` pads
  each entry by the band unless its metadata asks to draw under it (Koin's `navigation<ChatListRoute>(metadata = …)`),
  as UIKit's `edgesForExtendedLayout` and SwiftUI's `ignoresSafeArea` make it a screen's choice. Until then the auth
  screens and the chat screen lie under the band (the review's point 2).
- `windowChrome()` becomes a common class that `KotogramWindow` provides, null outside a Nucleus window, so the
  catalog and the screenshot tests can draw the desktop bar with a fake band without Nucleus's local. The band's 52 is
  still written twice (`KotogramWindowScaffold`, and the laptop row it was measured with). The traffic lights' 6 dp
  come with §2.6's toolbar modifier; the press on glass in the band
  ([macos-title-bar.md](../research/macos-title-bar.md) §3) stays in the fork.
- Nothing of this section has run in a window since the port: the desktop app compiles, and the band is seen only in
  the test.

### 2.6 The desktop's side navigation (decided 2026-12-02 and 2026-12-03)

Research and measurements: [macos-sidebar.md](../research/macos-sidebar.md).

- **One design for macOS, Windows and Linux**: the canvas's
  [Desktop](https://claude.ai/artifact/Dkps3Vy71u9cHiGeFh6Ny8#artboard-Desktop) artboard; every other desktop
  artboard was deleted on 2026-12-03.
- **The look is macOS 27's:** a plain column of the window's full height, flush with its leading edge, a hairline
  at its trailing edge. Not macOS 26's island floating over the content (the developer's call; AppKit's own
  sidebar and System Settings are the plain one on macOS 27.2.1). Not Material's navigation drawer either ("не
  материал, а именно вид macOS").
- **Opaque:** a colour of the theme, a step lighter than the list (`#222B37` beside the list's `#1A222C` in the
  canvas's dark look). No blur under it ("давай не прозрачный"), though one works on macOS (below).
- **Compose draws all of it**, the search field included (`SearchField`, no `NSSearchField`), on every desktop
  ("все будет на компоузе"). AppKit's own sidebar with native rows (`NSSplitViewController` above the scene, as
  UIKit's tab bar on iOS) was the other way; not taken.
- **In the column**, the canvas's numbers: 216 wide; the band of 52 on top; a search field 28 high and 10 from
  the column's edges, 9 under the band; a section label ("Чаты") of 11, semibold, in the secondary colour; rows
  of 28 with a 16 icon in the accent colour, 13 text, an unread count at the end in the secondary colour, the
  selection a light fill with corners of 8, 10 from the edges; Settings at the bottom. The search stays a node of
  the graph that takes the list's column (§2.2).
- **The window's buttons** stand in the column through Nucleus's `Modifier.macOSLargeCornerRadius()` on the window
  scaffold: an invisible `NSToolbar`, with which Nucleus places the buttons as AppKit does for a unified toolbar.
  Measured in the prototype's window: the first button's left edge at 19, the centres at 26, 49 and 72 across and
  26 down in the band of 52, AppKit's own numbers. `KotogramWindowScaffold` doesn't pass the modifier yet. On
  Windows and Linux the band on top of the column stays empty and drags the window; Nucleus's caption buttons
  stand at the window's top right, over the chat's pane.
- **The blur that was declined:** an `NSVisualEffectView` (behind-window, the sidebar material) under the column
  through Nucleus's `NativeView` blurs everything behind the window, other windows included; seen in the
  prototype's window on 2026-12-03, the same pixels as a plain AppKit window gives
  ([macos-sidebar.md](../research/macos-sidebar.md) §4). macOS only, and macOS 27's own sidebar is flat. Its code
  was removed the same day.
- **AppKit's numbers** to draw by (macOS 27.2.1): the band 52; a search field 10 from the column's edges, from 61
  down, 28 high; the rows from 98, 24 high by default, their selection 10 from the edges; System Settings' column is
  about 232 wide.
- **The list's bar beside the column** has no window buttons over it any more: in the prototype its title sits 40
  to the right because the row is still inset by the controls (§2.5).

## 3. The prototype

`:prototype` (Android, iOS, JVM) built the bar and the hand-made search transition apart from the design system, fitted
to a recording of Telegram for iOS. It was moved over on 2026-11-14 and deleted the same night; its description, the
measured choreography and the rules found on the way are in this section as it stands in
`refs/snapshots/ktg-9-before-native-nav`. Its references stay in `prototype/references/` (not committed). The last
piece of it, the `ChatsStand` fixture with its two transition tests, went with the morph on 2026-12-02.

## 4. Order of work

Done, uncommitted: `TopBar`, `TopBarActionScope`, `TopBarContentScope`, `TopBarScrollBehavior` in
`core:designsystem:components` behind `LocalTopBarOverride` and `TopBarStyle`, with the band's insets and drag area;
`ChatListScreen` on `Scaffold` and `TopBar`, the FAB; `ChatSearchRoute`, its screen, `ChatSearchViewModel` and
`ChatSearchRepository`. `SearchScaffold`, `BarAction` and `BarTextAction` are deleted. The morph of 2026-11-14 came and
went (§2.2).

Left:

1. The navigation bar and the platform's search (§2.2, "Next"): a prototype, then the port.
2. The catalog: the bar folded and under content; dark and laptop for them. The TopBar page's three screenshots are
   stale since its example changed on 2026-12-02.
3. The window: the entry decorator, the auth and chat screens below the band again; `windowChrome()` as a common class
   (§2.5).
4. `OptionPicker` and the catalog's `ScrolledUnder` on `Scaffold`.
5. The search itself: top chats, the global search, messages, an empty state.

## 5. To decide

1. Where the platform facts (`primaryActionInBar`, `editInBar`) live and what they are called; they are on
   `TopBarDefaults` for now.
2. Apple's action capsule and Edit: Compose, as now, or native glass (a `UIGlassEffect` container on iOS 26, an
   `NSGlassEffectView` on macOS 26 [U]). The WIP scaffold had UIKit's glass buttons there; they are Compose now so that
   they fade with the row, which a native overlay doesn't.
3. macOS: the Compose bar with AppKit's glass as overlays (needs the fork's `hitTest:`), or a real `NSToolbar` fed by
   the same items. Not seen in a window.
4. The edge under the bar: UIKit's measured one with its hairline, as now on every bar, or a softer one for the chat
   list.
5. Right-to-left: not checked on any look.
6. The sidebar (§2.6): its light look, and the theme's roles for its colours (the canvas has only the dark one).

## Sources

- Telegram for iOS, `master` on 2026-11-13: `submodules/ChatListUI/Sources/ChatListControllerNode.swift`
  (`activateSearch`, `deactivateSearch`), `submodules/SearchUI/Sources/SearchDisplayController.swift`,
  `submodules/SearchBarNode/Sources/SearchBarPlaceholderNode.swift`, `submodules/SearchBarNode/Sources/SearchBarNode.swift`,
  `submodules/TelegramUI/Components/ChatListHeaderComponent/Sources/ChatListNavigationBar.swift`,
  `submodules/Display/Source/CAAnimationUtils.swift`, `submodules/UIKitRuntimeUtils/Source/UIKitRuntimeUtils/UIKitUtils.m`
  (`make26SpringAnimationImpl`).
- UIKit: [`UINavigationItem`](https://developer.apple.com/documentation/uikit/uinavigationitem),
  [`UIScrollView.topEdgeEffect`](https://developer.apple.com/documentation/uikit/uiscrollview/topedgeeffect),
  `searchBarPlacementAllowsToolbarIntegration` ([forum](https://developer.apple.com/forums/thread/801471)).
- SwiftUI: [`safeAreaBar`](https://developer.apple.com/documentation/swiftui/view/safeareabar(edge:alignment:spacing:content:)).
- AppKit: [`NSSplitViewItem`](https://developer.apple.com/documentation/appkit/nssplitviewitem) (top and bottom
  accessories).
- Material 3 for Compose, read in material3 1.12.0-alpha03's sources: `AppBarRow` and `AppBarScope`,
  `AppBarWithSearch`, `SearchBarState`, `SearchBarDefaults.InputField`, `ExpandedFullScreenSearchBar`, `TopAppBar`
  with `subtitle`, `exitUntilCollapsedScrollBehavior`, `pinnedScrollBehavior(scrollableState)`, `Scaffold`,
  `Modifier.animateFloatingActionButton`, `Surface`. Foundation 1.12.1: `ScrollableState.lastScrolledForward`.
  NavigationEvent 1.1.1: `NavigationBackHandler`, `DirectNavigationEventInput`.
- Navigation 3 (JetBrains) 1.2.0-rc01: `NavDisplay(sharedTransitionScope = …)`, the metadata keys
  `NavDisplay.transitionSpec`, `popTransitionSpec`, `predictivePopTransitionSpec`, `LocalNavAnimatedContentScope`.
- Haze 2.0.1: `hazeBlur`, `hazeSource`.
- AnilibriaRefresh: `shared-ui/design-system/components/…/utils/CompositionLocals.kt`,
  `shared-ui/…/navigation/AnilibertyNavGraph.kt`.
- For the navigation bar (2026-12-02): Navigation 3 1.2's `SceneDecoratorStrategy`
  ([scene decorators](https://developer.android.com/guide/navigation/navigation-3/scenes/scene-decorators)) and the
  recipe `navscenedecorator` in [android/nav3-recipes](https://github.com/android/nav3-recipes); JetBrains,
  [Liquid Glass in a Compose Multiplatform app](https://kotlinlang.org/docs/multiplatform/ios-liquid-glass.html) with
  its alternatives; Calf's `calf-ui` (`ui/navigation`: a bare `UITabBar` over the Compose controller's view); UIKit's
  `UISearchTab.automaticallyActivatesSearch` (iOS 26, in the SDK's header).
- Nucleus (fork, `feature/native-view-overlay`): `WindowScaffold`, `WindowChromeInsets`, `Modifier.windowDragArea`,
  `TaoComposeSceneHost`.
