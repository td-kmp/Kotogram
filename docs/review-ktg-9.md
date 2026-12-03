# KTG-9 review: the commits of 2026-11-13

The six commits from the first Mac, `84bb688..af04135`, read on the second Mac on 2026-11-13 in the evening. Nothing
built or run (CLAUDE.md: ask before the first build); every point comes from the code, with a source where it goes
beyond it. No fixes made. The bar's way out is a design: [design/top-bar.md](design/top-bar.md).

**Since 2026-11-14** (uncommitted) the bar is rebuilt after [design/top-bar.md](design/top-bar.md), which settles
points 1, 3 to 12 and the last two of 15: `SearchScaffold` is gone, the chat list is a `Scaffold` with `TopBar`, and
the search is a screen of its own. Open: 2 (every other screen under the desktop band), 13 (`GlassButton`'s name and
the alpha that means prominence), 14 but for the search (Edit, the story and the new message still do nothing), the
first three of 15, and 16 to 20, which nobody touched.

## The chat list's bar (`af04135`, WIP)

1. **A tap on the bar opens the chat under it.** The header is a plain `Layout` (`SearchScaffold.kt:190-207`): the
   row's empty part, the blurred edge and the search zone's margins take no pointer. Compose hit-tests siblings from
   the top down and moves on when one has no pointer input there, so with the list scrolled under the bar a tap
   between Edit and the title lands on the chat behind. M3's `Surface` blocks this with `pointerInput(Unit) {}`
   (`Surface.kt:130`); UIKit's bar keeps its touches. On the desktop the same press should drag the window
   (`Modifier.windowDragArea()`, Nucleus); with `passThroughToContent = true` (`KotogramWindowScaffold.kt:33`) it
   clicks the chat and vetoes the drag, which Nucleus's KDoc warns about for "a list … scrolling behind the bar".
   `TopBar`'s `AppleTopBarOverride` (`TopBar.kt:175`) has the same hole: the country picker selects the row under
   its bar.
2. **Every screen but the chat list now lies under the desktop title band.** `KotogramWindowScaffold.kt:34` drops
   the `PaddingValues(top = band)` that `WindowScaffold` hands its content in `Overlay` mode, and
   `WindowInsets.safeDrawing` can't stand in: Nucleus reports `captionBar` and `systemBars` as 0 on purpose
   (`TaoComposeSceneHost.kt:485-496`, CMP shifts popups by them). The auth screens' `Scaffold(contentWindowInsets =
   WindowInsets.safeDrawing)` start at the window's top edge, under the traffic lights on macOS and Nucleus's caption
   buttons on Windows and Linux. What sits there differs per screen; not run.
3. **RTL isn't mirrored.** `TitleRow` places with `place`, not `placeRelative` (`SearchScaffold.kt:328-331`), and the
   FAB always goes right (`:148`). In Arabic, Persian or Hebrew Edit stays left, the actions right, and the window
   controls' start inset, which `windowChrome()` resolves for RTL, is added on the wrong side. `TopBar` uses
   `placeRelative`; `Scaffold`'s `FabPosition.End` mirrors.
4. **Side insets are ignored.** Only `statusBars.top` and `navigationBars.bottom` are read (`:114-115`). In landscape
   the title row and the search run under the iPhone's Dynamic Island and Android's cutout, and the FAB sits under a
   side navigation bar. M3's bar takes the system bars' top and sides; `Scaffold` places the FAB inside the content
   insets.
5. **The list ends under the navigation bar and the FAB.** `contentPadding` has only a top (`ChatListScreen.kt:117`):
   with three-button navigation the last chat can't scroll clear, and on Android the FAB covers the last row.
6. **The search can rest half-folded.** The fold follows `firstVisibleItemScrollOffset` while the first item is at
   index 0 (`SearchScaffold.kt:225-230`) and never settles. UIKit's `hidesSearchBarWhenScrolling` and Telegram snap
   it shown or hidden when the scroll ends; M3's `exitUntilCollapsedScrollBehavior` does the same over nested scroll,
   for any scrollable rather than one `LazyListState`.
7. **Two edge effects.** `EdgeEffect` (`:362-401`: tint 0.85, extension 14, fade 54, no hairline) beside `TopBar`'s
   `ScrollEdgeEffect`, measured in iOS 27.2's layers (`TopBar.kt:205-253`): one UIKit effect, two looks in one
   design system. The new one also keeps its blur attached at alpha 0 (`TopBar`'s returns early, `TopBar.kt:215`),
   builds its `HazeBlurStyle` and a `Brush` on every pass, and gets its height through `onSizeChanged` into state, a
   frame late.
8. **`SearchScaffold` is the chat list's layout inside the design system.** It owns the title row, Edit, the
   actions, the prominent action, the search, the folders' slot, the FAB, the blur, the content's haze source, the
   window band and a `LazyListState`. `TopBar` already has overrides, `TopBarScrollBehavior` and the measured edge
   effect; `SearchScaffold` goes around `LocalTopBarOverride`, so Android loses M3's `TopAppBar` (decided 2026-11-11:
   "Material = Compose's `TopAppBar` as it is") for a hand-made row tuned to resemble it (`rowHeight` 64,
   `horizontalPadding` 4, `titleStartInset` 12). `TitleRow` (`:261-334`) is a second `TopBarMeasurePolicy`.
9. **The style is the layout switch.** About 40 properties (`:530-764`). `showsEditAction`, `floatingPrimaryAction`,
   `searchInRow`, `centeredTitle` and `touchTargets` decide what exists and where, from `currentPlatform.isApple`
   inside the style (`:435-439`), and `foldDistance(0.dp)` doubles as "no fold". `rowTop`, `rowBottomGap`,
   `searchZoneHeight`, `searchBottomInset`, `panelBottomInset`, `edgeExtension`, `edgeFadeLength`, `edgeFadeSpec`
   and `fabSlideSpec` are fixed geometry and motion. CLAUDE.md's style rule, written after the same problem in
   `ChatListItemStyleScope` on 2026-11-11, puts them in code and `private val`s; platform branching isn't style.
10. **`HeaderMetrics` is a side channel.** A plain `var` (`:168-170`) written in the header's measure (`:223`) and read
    by the parent in the same pass for the content's padding (`:135`); it holds only because the header is measured
    first. A folding bar needs two numbers, its full height and its offset, which is what M3's `TopAppBarState` keeps
    (`heightOffset`, `heightOffsetLimit`). While folding, the header's height changes every frame, so the whole
    `SubcomposeLayout` remeasures and resubcomposes its three slots each frame; their children skip only while every
    argument is the same instance.
11. **`BarAction` and `BarTextAction` are `@Immutable` but never equal.** New instances with new lambdas on every
    recomposition (`ChatListScreen.kt:95-105`), compared by identity, so the bar recomposes with every change of the
    list's state (rows, typing, emoji), down to the glass buttons. M3's `AppBarRow` takes a non-composable builder
    (`AppBarScope.clickableItem`) read through `rememberUpdatedState` and `derivedStateOf`, and gets overflow into a
    menu with it.
12. **The FAB's scroll direction is arithmetic.** `firstVisibleItemIndex * 100_000 + offset` (`:412`) assumes rows
    under 100 000 px and overflows past index 21 474. `ScrollableState.lastScrolledForward` is the direction
    (foundation 1.12.1 has it) and M3's `Modifier.animateFloatingActionButton(visible, alignment)` the showing and
    hiding.
13. **`GlassButton` names the material, and prominence is a colour's alpha.** On Android and the web it is a filled
    `Button`. On Apple a transparent container means plain glass and any other colour prominent glass
    (`IosGlassButtonOverride.kt:50`, `MacGlassButtonOverride.kt:51`, `IosGlassIconButtonOverride.kt:34`,
    `MacGlassIconButtonOverride.kt:44`): Edit is plain glass only because `editButtonStyle` happens to be
    `Color.Transparent` (`SearchScaffold.kt:463-471`). SwiftUI's `.glass` and `.glassProminent`, M3's filled and text
    buttons are named variants. `ProminentButton`, the role, was the better name.
14. **Four buttons do nothing.** `OnSearchClick`, `OnEditClick`, `OnNewStoryClick` and `OnComposeClick` map to `Unit`
    (`ChatListViewModel.kt:76`) on every platform.
15. Smaller:
    - `ChatListTitle.kt:31-36` builds a new `ProgressIndicatorStyle` on every recomposition;
      `ChatListScreenStyle.kt:35` repeats `isDark()` as `luminance() < 0.5f`.
    - `KotogramWindowInfo` redefines `isWindowFocused` for every reader of `LocalWindowInfo` (text fields' cursor,
      focus indication) to get around a Nucleus bug that belongs in the fork; `isMinimized`, `isMaximized` and
      `isFullscreen` have no reader.
    - `windowChrome()` is an `expect` with three `null` actuals; a common class provided by `KotogramWindow` would let
      the catalog draw the desktop bar with a fake band.
    - 52 dp lives twice: `TitleBarHeight` (`KotogramWindowScaffold.kt:37`) and the laptop's `rowHeight`.
    - `SearchScaffold.kt:316-318` (`if (leading.width >` / `0` / `)`), and a `header` parameter that lands in
      `HeaderSlot.Panel` inside a composable called `Header`.

## `feature:connection` (`84bb688`, `b2023cb`, `a067d69`, `61454f6`)

16. **`OnlineOptions` and `NetworkTypeUpdates` depend on the concrete `DefaultConnectionRepository`**
    (`OnlineOptions.kt:17`, `NetworkTypeUpdates.kt:19`) for `inForeground` and `networkTypes`, which its interface
    doesn't have. CLAUDE.md: abstraction first, narrow read interfaces with richer internal ones. The class also does
    two jobs with different readers: the app's foreground flag and the shared network monitor.
17. **`ConnectionRepository` isn't about the connection.** One setter for a UI lifecycle fact
    (`ConnectionRepository.kt`), written by `ConnectionEffect`, which reports the foreground. Named after what they
    carry (the app's presence, TDLib's `online`), `ConnectionStateRepository` would be the only "connection" left.
18. **The title's delay sits in the data layer** (`DefaultConnectionStateRepository.kt:14`), so any later reader (a
    banner in a chat, logging) gets the delayed stream; the ViewModel of the one screen it serves is its place. It
    was decided on 2026-11-13 to keep it there, so this is an objection, not a bug. Its rule also lets a short
    reconnect through "Updating" show: ready, connecting and updating within 300 ms shows "Updating" 100 ms after
    the drop (`FlowExtTest.theDelayCountsFromTheStateAfterReady`).
19. **The Windows monitor races.** `report` changes the captured `last` from COM's threads (`ConnectivityChanged`) and
    from `comThread` (the first reading) without synchronisation (`WindowsNetworkMonitor.kt:44-62`); one process-wide
    `connectivityListener` (`NetworkEventsSink.kt:23`) means a second collector replaces the first and its
    `awaitClose` silences both; after `close` for a failed `Advise` the first reading is still sent (`:61-62`). Only
    `shareIn` keeps it to one collector today.
20. **The Apple monitor is written twice**: `IosNetworkMonitor.kt` and `core:platform:macos`'s `MacNetworkMonitor.kt`
    are the same `nw_path_monitor` code with different enums.

Holds up: the default network callback with its `onLost` ordering, `sendOptions` diffing what it sent, the delay's
tests on virtual time, `KoinGraphTest` against real TDLib, and the research notes behind every platform choice.

## Kotlin 2.4 (`496e884`)

Nothing found. The flags now go to the `kotlin` extension per plugin id; every module applies one of the three ids.
