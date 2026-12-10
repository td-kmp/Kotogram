# The scroll edge effect and the chat list's top (2026-12-10)

The developer saw two things in the evening's screenshots and asked for a deep look, one general solution, a self-review,
and only then the code:

- On macOS, iPhone, iPad and Android, the folders' tab row lies over the chat list's first row ("Archived Chats").
- Material's navigation bar should be translucent with the blur from the start. Today the blur shows only after a
  scroll, and only under the top bar. The developer called the effect a crutch.

## 1. Findings

### 1.1 Why the tabs lie over the list

The overlap isn't a layout bug. It comes from the list's scroll position.

- **A probe in the real app** (the desktop app on the developer's account, temporary logs, since removed):
  1. Material 3's `Scaffold` gives the pager 52 dp of top padding, and 100 dp once the tabs appear (52 + 48). That is
     correct: M3 1.13 hands the content one `PaddingValues` backed by `mutableStateOf`, written while it measures, before
     the body is subcomposed (`Scaffold.kt`).
  2. Fifty chats arrive: `firstVisibleItemIndex = 0`, offset 0.
  3. The archive summary arrives and its row is inserted at index 0: `firstVisibleItemIndex = 1`, offset 0.
- **What happens:** `LazyColumn` keeps the first visible item by its key. The first chat stays where it was, and the
  archive row lands above it, in the top padding under the title and the tabs. The list behaves as if it had been
  scrolled down by one row. A warm start, where the archive summary comes before the rows, doesn't show the overlap,
  which is why the second desktop run looked right.
- **The second half of the bug:** content now lies under the top bar, but the bar shows no edge effect.
  `TopBarScrollBehavior.isContentUnderBar` falls back to the nested-scroll `contentOffset` when the screen gives it no
  `ScrollableState`, and the chat list, a pager of lists, gives none. Nobody has scrolled, so the effect stays hidden,
  and the row shows through the transparent bar.
- **A headless test didn't reproduce it.** Rows from the first frame, then an archive row, kept index 0. Only the real
  sequence (an empty list, then rows, then the archive) did.

### 1.2 Why the blur comes only after a scroll

- `ScrollEdgeEffect` sits behind an `AnimatedVisibility` that `TopBar` drives from `isContentUnderBar`:
  `scrollIndicatorState.scrollOffset > 0` with a `ScrollableState`, otherwise the nested-scroll `contentOffset`. This
  is the crutch. Programmatic scrolls, key anchoring (1.1), pagers and initial positions all get it wrong, and nothing
  like it exists for a bottom edge.
- **The gate is needed because the pipeline isn't neutral.** `graphicsLayer { colorFilter = EdgeColorFilter }` covers
  the Haze blur and the tint drawn after it. The matrix measured from UIKit (iOS 27.2) keeps greys in its linear part:
  each row sums to 1.0. But its constant offset of +7.65 brightens a plain background by about 3 levels under a 0.6
  tint, and a hairline is drawn too. Always on, it would show a band and a line on an empty screen.
- **Material's bar has no effect at all since `0b6e205`.** `ScrollEdge.Bottom` is still in `ScrollEdgeEffect` but has
  no caller. The docked host lays the bar in a `Column` under the content, so no content runs under it to blur, and
  `ShortNavigationBar` is opaque (`surfaceContainer`).

## 2. What the references do

| Source | What the effect follows | Notes |
|---|---|---|
| UIKit, iOS 26 (`UIScrollEdgeEffect`) | Nothing: `isHidden` is false by default | The effect is the scroll view's (`topEdgeEffect`, `bottomEdgeEffect`). Its style is `.soft`, or `.hard`, which adds "a hard cutoff and dividing line". A custom overlay shapes it with `UIScrollEdgeElementContainerInteraction(scrollView, edge)`. |
| SwiftUI (`safeAreaBar`, `scrollEdgeEffectStyle`, `scrollEdgeEffectHidden`) | Nothing: "By default, a scroll view renders an automatic edge effect" | `safeAreaBar(edge:)` insets the safe area and extends the edge effect of the scroll views under it. |
| Apple HIG, Scroll views (updated 2026-06-08) | "Only use a scroll edge effect when a scroll view is behind floating interface elements" | "They don't block or darken like overlays." One effect a view; a pane each in split views, at the same height. |
| Telegram iOS (`EdgeEffectView`, `4334a02`) | Nothing: the header's top effect hides only through `hasEdgeEffect`; the list's bottom effect shows whenever a bar is there (`edgeEffectHeight > 21`) | Header: blur, tint 0.85, an edge of up to 54 pt, 14 pt past the bar. List bottom: the list's background at 0.6, no blur, an edge of up to 40 pt, the bottom inset + 8. |
| Haze 2.2 recipes ("Scaffold chrome", "Navigation3 transitions") | Nothing | `hazeSource` on the scrolling content, or on the whole `NavDisplay`. The effect goes on bars in sibling slots, "outside the source subtree". The content takes the bars' heights as `contentPadding`, so it scrolls under them. |
| Tivi's `HazeScaffold` | Nothing: `blurTopBar` and `blurBottomBar` are fixed flags | The same layout as Haze's recipe. |
| Haze on Android | — | API 33 and up: blur. API 31–32: blur with extra redraws. API 30 and below: no blur by default; a scrim through `fallbackColorEffect`. |
| Compose Foundation 1.13 | — | `LazyListState.canScrollBackward` and `canScrollForward` are snapshot state. `canScrollForward` is `index < itemsCount \|\| currentMainAxisOffset > maxOffset`, `maxOffset` being the viewport without its paddings: content under the bottom padding or beyond. `requestScrollToItem(index)` sets the position "rather than maintain the index based on the first visible item key", for the next remeasure only. |
| UIKit `setContentScrollView(_:for:)` | — | The explicit link from a bar to the scroll view it tracks, for pagers and nested scroll views. |

**The common model:**

- The effect is a property of a scrolling content's edge.
- It is on wherever a bar lies over that edge, and it isn't tied to the scroll position.
- It is invisible over an empty background because it neither darkens nor brightens it.
- Only a hard style's dividing line, like macOS's titlebar separator, follows whether content is under the edge.

## 3. Design, as decided

The developer's calls on the same evening:

- The effect follows whether content is really under the edge.
- At rest the bar shows the colour its caller gives it: transparent or the screen's background.
- The hairline follows the same state.
- The API is modifiers.
- The iOS bottom under UIKit's tab bar stays untouched.

So the model is Material 3's `containerColor` at rest, with the edge effect in the role of its
`scrolledContainerColor`. Whether content is under the edge comes from the list, as UIKit's
`setContentScrollView(_:for:)` links a bar to its scroll view.

1. **Public API: modifiers on the content.**
   - `rememberTopAppBarScrollBehavior()` takes no arguments. `Modifier.topAppBarScrollSource(behavior, list)` goes on what
     the bar folds over and blurs (nested scroll and the Haze source), and links the list whose start the top edge
     follows (`canScrollBackward`).
   - `Modifier.navigationBarScrollSource(list)` links a tab root's list to the navigation bar's edge, which follows its
     end (`canScrollForward`). It reads `LocalNavigationBar` in a `Modifier.Node`.
   - The chat list puts both on its pager, with the current page's `LazyListState`, which the screen now keeps for
     each list.
2. **Inside the design system, one modifier draws the effect.**
   - `Modifier.scrollEdgeEffect(edge)` goes on a bar's container, after its resting `background(containerColor)`.
   - It draws Haze's blur (`HazeBlurStyle`, with the colour matrix as a `HazeColorEffect`), the even tint and the
     hairline, behind the bar's content.
   - The fade-in is Haze's `alpha` read from an `Animatable` in the style block. Haze resolves a style under snapshot
     observation, so the fade needs no recomposition (Haze docs, `blur/usage.md`).
   - `ScrollEdgeState` (`rememberScrollEdgeState(edge)`) holds the Haze source, the linked list, the fade and the look:
     `surface` at 0.6/0.5, an `onSurface` hairline at 10%, 15 dp of blur from 16 dp before the inset, 200 ms. The look
     comes from the theme, so the bars' styles no longer carry `edgeBlurRadius`, `edgeTintAlpha` and the rest.
3. **The colour matrix stays neutral** (its offset solved for `surface`, *own*). Over content it is UIKit's measured
   linear part. As the effect fades in, it doesn't flash a band.
4. **The bars:**
   - `TopAppBar` with a behaviour draws `containerColor` at rest on both looks; Apple's look without a behaviour stays
     unpainted.
   - Material's bar is transparent over `background(containerColor)` and the effect, when the docked host gives it an
     edge. Standalone, it is opaque.
   - The docked host lays the bar over each tab root, measures the bar first (M3 `Scaffold`'s order) and gives its
     height to the root as `LocalNavigationBar.insets`. The root's content is the bar's Haze source.
5. **Blur stays forced on** (`blurEnabled(true)`), so Android below 12 blurs through Haze's RenderScript delegate, as
   before. Haze's default scrim there was tried and reverted at the developer's word.
   - The bottom edge's falloff runs to the layer's end: a modifier has no height to start it before the system inset,
     unlike the old composable.
6. **The chat list keeps its start in view** (`requestScrollToItem(0)` when the first key changes at the start).

## 4. Self-review

- **Gated rather than always on, against the references.** UIKit, SwiftUI, Telegram and Haze keep the effect on. The
  developer wants a bar at rest to show its own colour, possibly transparent, which an always-on opaque blur can't do.
  The gate is now the list's real state, not the nested-scroll offset, so it holds where the old one failed:
  programmatic scrolls, key anchoring (1.1), pagers and first frames. The effect fades in over 200 ms (Haze's alpha),
  and the hairline goes with it.
- **The link is explicit.** A screen that doesn't link its list gets no effect, and a pager must link its current
  page: the chat list keeps a `LazyListState` for each list (`key(list) { rememberLazyListState() }`, so each is
  still saved). That is UIKit's own trade-off with `setContentScrollView(_:for:)`.
- **Modifiers.**
  - `navigationBarScrollSource` reads `LocalNavigationBar` once, in `onAttach`, a supported `Modifier.Node` read.
  - The link is undone in `onDetach`, so a list leaving the composition no longer drives the bar.
  - A list moved to another host without leaving the composition would keep its old link. Not a case here.
- **Haze's alpha at 0 [U].** It isn't known whether Haze still captures its source while the effect is hidden. At rest
  a source is stable and its capture reused (`performance.md`); while scrolling, the effect is mostly visible anyway.
  Not measured.
- **The bottom falloff changed:** blur intensity rises to the bar's very end instead of reaching full strength above
  the system bar's inset, because a modifier gets no height to place it. It looks softer at the bottom [U: compare on
  a device].
- **The overlay changes Android's insets.** The content used to consume the system bar's inset under a docked bar; it
  now pads by the bar's height, measured before the content in the same pass (M3 `Scaffold`'s order), through
  `safeDrawing ∪ LocalNavigationBar.insets`. That union counts nothing twice, and every root reads it already. A root
  now fills its constraints, as a `Scaffold` does: an empty root first placed the bar above itself
  (`NavigationBarTest` caught it).
- **The neutral matrix** loses UIKit's flat +3% over content. It is kept for the fade-in, where the measured one would
  flash a band over a plain background.
- **Below API 31** the effect keeps Haze's experimental RenderScript blur (`blurEnabled(true)`), at the developer's
  call: it may lag a frame behind the content there (Haze's `platforms.md`).
- **`requestScrollToItem` cancels a scroll in progress.** It's called only when the first key changes while the list
  is exactly at its start.
- **Not covered:** the iOS bottom (left alone at the developer's call) and RTL.

## 5. Checks (done)

- `ScrollEdgeEffectTest`:
  - The top edge is hidden while the list is at its start, and fades in (visibility 1) once the list scrolls.
  - The docked bar lies at the root's bottom, and its height is the root's `LocalNavigationBar.insets`.
  - Its edge shows from the start under a long list and goes away at the list's end.
- `ChatListStartTest`: the cold start's order (empty, rows, then the archive at index 0) keeps index 0. With the fix
  turned off it fails (`expected 0, was 1`). A list scrolled away keeps its rows.
- `NavigationBarTest`, the chat list's screenshot tests and the catalog's 71 screenshot tests (1% threshold) pass.
- On screen, the developer's account, Android emulator:
  - At rest: the tabs above the list, the top bar its own colour, and the Material bar translucent over blurred rows
    from the start.
  - Scrolled: the top effect with its hairline.
  - The 1920×1200 tablet: the same in the list's column.
- On screen, macOS: the tabs above the list on a start that used to overlap.
