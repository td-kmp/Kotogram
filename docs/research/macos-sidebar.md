# The sidebar and the window's buttons on macOS

Written on 2026-12-02 (macOS 27.2.1, Xcode 27.2, Nucleus `3.0.0-dev-202611061347` from the developer's fork). The
question: does macOS have a sidebar of its own that takes the window's buttons into its bounds, and how is that built.
The decision that followed is in [top-bar.md](../design/top-bar.md) §2.6: on 2026-12-03 the developer chose macOS
27's look drawn in Compose, opaque, the same on every desktop; the blur of §4 works but was declined.

## 1. What AppKit does

- **The sidebar** is a split view item with the sidebar behaviour: `NSSplitViewController` and
  `NSSplitViewItem(sidebarWithViewController:)` [1]. It is full height, under the title bar, when the window has
  `.fullSizeContentView` (WWDC20 [2], 2:05 to 2:23; `allowsFullHeightLayout` is true by default [3]). Since macOS 26
  AppKit gives such an item its glass by itself (WWDC25 [4], 4:30).
- **The buttons are the window's, not the sidebar's.** They stay in the title bar; the sidebar only reaches under
  it. Where they stand follows the window's toolbar: with `toolbarStyle = .unified` [5] the band is 52 and the buttons
  move in and down (§2). Nothing in the public API places them.
- **macOS 26 against 27:** WWDC25 describes the sidebar as "a pane of glass that floats above the window's content"
  and a larger corner radius for windows with a toolbar [4]. On macOS 27.2.1 neither is there (§2): the sidebar is
  flush with the window and every window style has the same corner. macOS 26 was not at hand; the developer confirms
  it floated as an island there.

## 2. Measured on macOS 27.2.1

A throwaway AppKit app (`prototype/references/macos-sidebar/Reference.swift`, git-ignored with its screenshots): a
1000 × 640 window with `.fullSizeContentView`, a split view controller with a sidebar (an `NSOutlineView` source list,
an `NSSearchField` as a top-aligned `NSSplitViewItemAccessoryViewController`) and a content item. Frames from AppKit,
points from the window's top left; the buttons also from pixels.

| Window | Band | Close button, left and top | Centres | Corner, best circle |
|---|---|---|---|---|
| Title bar only | 32 | 9, 9 | 16, 39, 62 at 16 | 16.5 |
| `.unified`, empty or with items | 52 | 19, 19 | 26, 49, 72 at 26 | 16.5 |
| `.unifiedCompact` | 40 | 12, 13 | 19, 42, 65 at 20 | 16.5 |
| The prototype without a scaffold | none | 7, 7 | 14, 37, 60 at 14 | 16.5 |
| The prototype, §3's modifier, band 52 | 52 | 19, 19 | 26, 49, 72 at 26 | 15.5 |

- **The sidebar's views:** the item's wrapper holds an `NSGlassEffectView` (corner radius 0) of the item's whole
  frame, from the window's left edge and of its full height, and an `NSSplitDividerView` 0.5 wide at the trailing edge.
  The title band over the sidebar is a transparent `NSTitlebarBackgroundView`; the content's part has its own. The
  default minimum thickness is 144. With `automaticallyAdjustsSafeAreaInsets` on the content item the content's frame
  runs under the sidebar and shows through the glass.
- **Inside it:** the search field 10 from the edges, from 61 down, 28 high (large control size), in an accessory band
  of 46 under the title band; the rows from 98, 24 high by default; the selection 10 from the left edge.
- **System Settings** (a crop of its window's corners only, the window inactive): the buttons and the field at the same
  positions, the column about 232 wide, flush with the window.
- **Colours, dark appearance:** the sidebar (37, 38, 41) over a window background of (30, 31, 32), flat over its whole
  area: nothing of what is behind the window shows in it, by a window capture or by a region capture over a striped
  window (§4).
- **Hosting:** the split view added as a plain subview instead of `contentViewController` gives a byte-identical
  screenshot. In a clipping container above another content view in the frame view it looks the same, and `hitTest`
  gives the sidebar's controls inside the container, the other content view outside it, the close widget, and
  `NSToolbarView` in the band.

## 3. What Nucleus has

- **`Modifier.macOSLargeCornerRadius()`** (`decorated-window-core`, `TitleBarModifiers.kt`; read by `WindowScaffold`
  and `TitleBar`): installs an invisible `NSToolbar` (`nativeApplyLargeCornerRadius` in `NucleusTaoMetal.m`). Nucleus
  lays the buttons out itself (`applyButtonConstraints`): centred in the title bar's height, the first at
  `min(height / 2, 20)` plus 6 when the window has a toolbar, 23 apart. With the band of 52 that is AppKit's unified
  row exactly (§2's last line). On macOS 27 the corner doesn't grow with it.
- **`Modifier.windowGlassRegion(kind, cornerRadius)`** (`decorated-window-tao`, `WindowGlassRegion.kt`): hosts a real
  `NSSplitViewController` with a sidebar, content-list or inspector item in the frame view below the content view,
  clipped to the composable's bounds and click-through, and clears the Compose surface to transparent while a region
  is active. What the composable and everything behind it leave unpainted shows AppKit's pane. Nucleus's own sample:
  `examples/lab/probes/window/…/ChromeLabWindow.kt`.
- **`WindowAppearance(mode)`** forces light or dark on the window's native surfaces; `WindowsBackdrop` is the Windows
  counterpart of a material. Nucleus exposes no behind-window blur, but `NativeView` takes any `NSView` and, unless
  `placedAsOverlay`, puts it below the Compose surface with a hole punched over it and the `content` slot drawn on
  top (its KDoc).
- **`NativeView(placedAsOverlay = true)`** adds its view to the frame view above the content view (seen in a crash's
  backtrace: `nativeAddSubviewAbove`), which is where §2's last experiment put AppKit's sidebar.

## 4. Seen in the prototype's window

**2026-12-03, the blur of what is behind the window.** A window capture (`screencapture -l`) renders the window
alone: an `NSVisualEffectView` with `.behindWindow` comes out flat (68, 68, 70) whatever is behind it, in AppKit's
window and in ours alike. So each window was put over a striped window of a throwaway app
(`prototype/references/macos-sidebar/Blur.swift`) and the screen's region captured, after checking in
`CGWindowListCopyWindowInfo`'s front-to-back order that no ordinary window lay in front:

| Window | By window | By region over the stripes |
|---|---|---|
| AppKit, an `NSVisualEffectView` sidebar (`.sidebar`, `.behindWindow`, `.active`) | flat (68, 68, 70) | the stripes blurred: (68, 67, 38) to (36, 68, 52) along a row |
| AppKit, `NSSplitViewController`'s sidebar | flat (38, 38, 41) | flat (38, 38, 41) |
| The prototype, the same effect view under the Compose column through `NativeView` | flat (68, 68, 70) | the same pixels as AppKit's |

Other windows show through, not only the wallpaper. The effect view is forced active; AppKit's default follows the
window's key state.

**2026-12-02, Nucleus's glass region**, superseded by the above:

`KOTOGRAM_PROTOTYPE=window` with `KotogramWindowScaffold(Modifier.macOSLargeCornerRadius())` and the sidebar's column on
`windowGlassRegion(Sidebar)`: the buttons at §2's unified positions; under the column a flat (25, 25, 27) that isn't
Compose's, a hairline of (53, 53, 54) at its trailing edge that Compose doesn't draw, then the list's (26, 34, 44).
The pane is darker than AppKit's own window's (37, 38, 41); the cause isn't found. The list's bar still insets its
row by the window's controls, so its title sits 40 to the right.

## 5. The ways to build it

1. **Compose's column over Nucleus's toolbar and a blur** (taken on 2026-12-02, the blur on 2026-12-03): the buttons
   and the blur are the system's (an `NSVisualEffectView` through `NativeView`, §4), the rows and the field are ours,
   one sidebar for every desktop.
2. **AppKit's sidebar whole**, above the Compose scene as UIKit's tab bar is on iOS: a source list, the field as an
   accessory inside the glass. §2 shows AppKit allows the hosting; never tried in a Nucleus window, and every row
   feature would be written twice.
3. **The split view controller as the window's content** with the Compose view inside its content item: needs tao and
   Nucleus to follow a view that resizes without the window. Not considered further.

## 6. Not checked

The light appearance, another wallpaper, an inactive window of ours, the blur's cost; macOS 26; who gets a press in the band with the
toolbar there ([macos-title-bar.md](macos-title-bar.md) §3); full screen; right-to-left (Nucleus mirrors the buttons);
Windows and Linux.

## Sources

1. https://developer.apple.com/documentation/appkit/nssplitviewitem/init(sidebarwithviewcontroller:)
2. "Adopt the new look of macOS", WWDC20: https://developer.apple.com/videos/play/wwdc2020/10104/
3. https://developer.apple.com/documentation/appkit/nssplitviewitem/allowsfullheightlayout
4. "Build an AppKit app with the new design", WWDC25: https://developer.apple.com/videos/play/wwdc2025/310/
5. https://developer.apple.com/documentation/appkit/nswindow/toolbarstyle-swift.enum/unified

Rerun the reference: `swiftc -O prototype/references/macos-sidebar/Reference.swift -o ref && ./ref <out-dir>`. The
blur check: `Blur.swift` beside it (its header says how; wrap the binary in an `.app` so its windows come to front).
