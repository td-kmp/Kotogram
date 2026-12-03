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
ChatListRoute: ChatListScreen                        TopBar ← LocalTopBarOverride (Material | Apple)
└─ Scaffold (Material 3, glue only)                  ├─ title · navigation · actions (items) · content
   ├─ topBar = TopBar(actions = search, …) {         ├─ background: the scroll edge effect, drawn with Haze
   │     FolderTabs(…)                               ├─ TopBarContentScope: Modifier.collapsible()
   │  }                                              └─ TopBarScrollBehavior: M3's TopAppBarState + nested scroll
   ├─ floatingActionButton = FAB (Material)          SearchField(onCancel)
   └─ content = ChatList(innerPadding)
ChatSearchRoute: ChatSearchScreen                    shared: RootNavigation
└─ Scaffold                                          NavDisplay
   ├─ topBar = TopBar { SearchField(onCancel) }
   └─ content = results(innerPadding)
```

### 2.1 The API

```kotlin
@Composable
fun TopBar(
    modifier: Modifier = Modifier,
    title: (@Composable () -> Unit)? = null,
    navigation: (@Composable () -> Unit)? = null,
    actions: TopBarActionScope.() -> Unit = {},
    windowInsets: WindowInsets = TopBarDefaults.windowInsets,
    scrollBehavior: TopBarScrollBehavior? = null,
    style: TopBarStyle = TopBarStyle,
    content: @Composable TopBarContentScope.() -> Unit = {},
)

sealed interface TopBarActionScope {
    fun clickableItem(onClick: () -> Unit, icon: ImageVector, label: String, enabled: Boolean = true)
    fun prominentItem(onClick: () -> Unit, icon: ImageVector, label: String, enabled: Boolean = true)
    fun customItem(content: @Composable () -> Unit)
}

sealed interface TopBarContentScope {
    fun Modifier.collapsible(): Modifier
}

@Stable
class TopBarScrollBehavior internal constructor(…) {
    val collapsedFraction: Float
}

@Composable
fun rememberTopBarScrollBehavior(content: ScrollableState? = null): TopBarScrollBehavior

fun Modifier.topBarScrollSource(behavior: TopBarScrollBehavior): Modifier

object TopBarDefaults {
    val windowInsets: WindowInsets
    val primaryActionInBar: Boolean
    val editInBar: Boolean
}
```

- **`content`** is whatever lies under the title row: the folders, a search field, a banner. In its scope
  `Modifier.collapsible()` makes an element fold away with the scroll and the rest stays, as Material Components'
  `AppBarLayout` children with and without scroll flags. The bar knows nothing about search, and an `accessory`
  parameter would only be a second `content` (the developer's call). A bar with no title, navigation and actions has
  no row at all: the search's screen is `TopBar { SearchField(…) }`.
- **`actions` is a builder of items** after M3's `AppBarScope`, read as `AppBarRow` reads it (`rememberUpdatedState`
  and `derivedStateOf`), plus a prominent item (own addition: iOS 26's and macOS 26's prominent bar item; M3 has
  none) and `customItem` for what is no icon (the catalog's switches; M3 has it too). Items, not composables, so a
  look can group them:
  - Material: an `IconButton` each, the prominent one filled. `AppBarRow` would add overflow into a menu.
  - Apple, touch: the plain items share one capsule and the prominent one has its own circle, as Telegram keeps its
    icons ([macos-title-bar.md](../research/macos-title-bar.md) §6). Compose draws them; whether they become native
    glass is §5.
  - Apple, laptop: a `GlassIconButton` each, AppKit's toolbar buttons.
- **`navigation`** stays a slot: Back is a `GlassIconButton`; the chat list's Edit is a `Button` styled as a pill, so
  that it fades with the row (§5).
- **The background is the bar's own first layer:** the scroll edge effect measured from UIKit for the option picker
  ([designsystem.md](designsystem.md#components)), on every look, shown while content is under the bar. One effect in
  the design system, which is what the review's point 7 asked for. The prototype's softer take (the blur fading out
  over the bar's last 12 dp, no hairline) wasn't ported: §5.
- **The bar takes presses:** `pointerInput(Unit) {}`, as M3's `Surface` does (`Surface.kt:130`), so a press on its
  empty part doesn't reach the row scrolled under it. In a desktop window's band it is also Nucleus's
  `Modifier.windowDragArea()` (drag, double click to zoom); compiled, not tried in a window.
- **`windowInsets`:** `TopBarDefaults.windowInsets` is `WindowInsets.safeDrawing`'s top and sides, which puts the row
  where UIKit puts its own on an iPhone. In a desktop window with a title band (§2.5) it is the band: the row takes the
  band's height and lies between the window's controls, and what is under the row keeps the window's width. A bar in a
  sheet passes its own insets, as `OptionPicker` does.
- **`style`** keeps what a theme, a form factor or a caller changes: colours (the container, the content, the action
  capsule, the prominent item), the title's typography role, the row's height and side padding, the centred title, the
  edge effect's values. Which parts exist and where they go is the override's and the screen's.
- **`TopBarDefaults.primaryActionInBar` and `editInBar`** are the platform's conventions a screen needs to lay itself
  out (§2.4, §5).

### 2.2 Search

**Since 2026-12-02 the search is a plain route.** The morph between the list's bar and the search's (two `sharedBounds`
pairs, `SearchBarPlaceholder`, `SearchField`'s `expansion`, the backdrop's fades, the glass field's choreography) is
removed at the developer's word. The tree that had it is `refs/snapshots/ktg-9-before-native-nav`, and the hand-made
transition before it `refs/snapshots/ktg-9-before-refactor`; what the references do, what was tried and what was
measured is in those trees' copies of this section.

- **`ChatSearchRoute`** is an entry pushed over `ChatListRoute` with the platform's own transition, opened by a search
  item among the list bar's actions. Its screen is a `Scaffold` with `TopBar { SearchField(onCancel = …) }` and the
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

### 2.3 `TopBarScrollBehavior`

- It holds M3's `TopAppBarScrollBehavior` from `TopAppBarDefaults.exitUntilCollapsedScrollBehavior()` on a
  `rememberTopAppBarState(initialHeightOffsetLimit = 0f)`: `heightOffset`, `heightOffsetLimit`, and the snap and fling
  settling over nested scroll, for any scrollable.
- `collapsible()` writes `heightOffsetLimit` as minus the element's measured height while measuring, as M3's
  `TopAppBar` writes its own, and folds the element by `heightOffset` with a fade. A bar with nothing collapsible
  never folds.
- "Content under the bar", which shows the blur: with a `ScrollableState`, its `scrollIndicatorState.scrollOffset >
  0`, as material3 1.12.0-alpha03's `pinnedScrollBehavior(scrollableState)` and `enterAlwaysScrollBehavior(…)` decide
  that the content is at its start; without one, `TopAppBarState.contentOffset < 0`. Those overloads take the state
  only for this and still fold through nested scroll; there is no `exitUntilCollapsed` overload.
- The content's side stays one modifier: `Modifier.topBarScrollSource(behavior)` is `nestedScroll(connection)` plus
  `hazeSource`.

### 2.4 The screen

```kotlin
val listState = rememberLazyListState()
val bar = rememberTopBarScrollBehavior(listState)
val primaryInBar = TopBarDefaults.primaryActionInBar
Scaffold(
    topBar = {
        TopBar(
            title = { ChatListTitle(state.connection) },
            navigation = if (TopBarDefaults.editInBar) { { EditButton(onEdit) } } else null,
            actions = {
                clickableItem(onSearchClick, KotogramIcons.Search, searchLabel)
                clickableItem(onNewStory, KotogramIcons.Camera, storyLabel)
                if (primaryInBar) prominentItem(onCompose, KotogramIcons.Compose, newChatLabel)
            },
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
    LazyColumn(Modifier.fillMaxSize().topBarScrollSource(bar), listState, padding) { … }
}
```

- **`Scaffold`** is Compose's counterpart of the navigation controller's safe area: it measures the bar first, places
  the content under it, feeds the content one `PaddingValues` backed by state so a change doesn't recompose it
  (`Scaffold.kt:145`), and puts the FAB above the navigation bar inside the side insets, mirrored in RTL. It knows
  nothing about chats, and the auth screens already use it. `OptionPicker` and the catalog's `ScrolledUnder` still lay
  themselves out with `onSizeChanged { barHeight = … }`, which lays the first frame out without the bar (§4).
- **`primaryActionInBar` and `editInBar` are platform conventions**, and `currentPlatform` is
  `@InternalDesignSystemApi`. Own design: the design system publishes them as facts, as `mediaQueryInfo()` publishes
  the form factor; for now on `TopBarDefaults` (§5). The primary action is a bar item on Apple and on laptops and a
  FAB on Material touch screens; Edit exists on Apple's touch screens (Android selects by long press, the Mac by
  pointer). The screen decides with them; no component hides itself.
- **The screen's style** (`ChatListScreenStyle`) holds the bar's own: 16 at the sides, and on a laptop a title at the
  start; and Edit's pill.

### 2.5 The desktop window's title band

- `KotogramWindowScaffold` drops `WindowScaffold`'s top padding, and `WindowInsets.safeDrawing` is 0 on the desktop
  because Nucleus reports the band as 0 on purpose: CMP would shift every popup by it
  (`TaoComposeSceneHost.kt:485`). So every screen starts at the window's top, under the band.
- **What the bar does there now:** `TopBarDefaults.windowInsets` is the band (`WindowBandInsets`, from Nucleus's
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
