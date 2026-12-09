# Navigation: tabs and the suite around them

Written on 2026-12-03 (KTG-9), uncommitted. The developer's words that set it: native navigation behind one wrapper
("Чтоб была одна обертка какая-то"), the most elegant use of Navigation 3 including its alphas, snapshots and
experimental prototypes, iOS on Compose, the bar only at a phone's tab roots and always elsewhere, a badge, the folders
in the navigation where it is at the side, the web always the desktop's layout with a minimum size. [U] marks what
wasn't checked; "own design" what no library or platform prescribes.

## 1. What Navigation 3 offers (read on 2026-12-03)

- **1.2 (Kotogram's, JetBrains' `navigation3-ui` 1.2.0-rc01):** `SceneDecoratorStrategy`, a hoisted `SceneState`
  (`rememberSceneState` → `NavDisplay(sceneState, navigationEventState)` with `NavigationBackHandler`), entry metadata.
- **1.3.0-alpha06 (Google's Android artifact only; JetBrains has published up to 1.2.0):** `TitleMetadataKey` and
  `UrlMetadataKey` (a scene's title and address for the window and the browser), deferred transitions for predictive
  back, `EntryProviderScope` open. androidx-main after it, to 2026-12-02: fixes only.
- **android/nav3-recipes, branch `bsagmoe/responsive-nav-decorator` (2026-10-13, not in main):** the Nav3 team's bar
  and rail as a scene decorator: `movableContentOf` with a stationary shared element, a hoisted scene state, the
  chrome's insets through `LocalNavInsets`, an opt-out by metadata, same-tab against cross-tab transitions.

## 2. The shape

- **What belongs to a scene is a decorator, what belongs to the window is outside `NavDisplay`** (own design, from the
  branch above). A phone's bar on Android is the recipe's decorator (`rememberNavigationBarSceneDecoratorStrategy`,
  adapted): it leaves with the list when a chat opens and stays under the leaving chat during predictive back. A
  tablet's rail and the desktop's column stand beside `NavDisplay` and never move between scenes.
- **A back stack a tab** (`NavigationState`, adapted from the recipe's): the start tab first, each tab opened on its
  first visit, all saved as one value with the keys' polymorphic serializer. Each tab decorates its own entries, so a
  tab left keeps its screens' state and view models; a content key carries its tab's name because two tabs may show
  the same chat.
- **`DefaultNavigator`:** a `TopLevelNavKey` selects the tab of its class and becomes its root (a folder replaces the
  chats tab's root, the chat beside it stays); `selectTab` returns to a tab as it was left; any other key goes on the
  current tab. Back from another tab's root returns to the start tab where the suite says so (Material's bar and rail:
  Android's start destination), and does nothing where tabs are independent (Apple, the desktop).
- **The suite** (`core:designsystem:components`, `NavigationSuiteScaffold` + `NavigationSuiteBar` +
  `NavigationSuiteBarLayout`): items with children, a selected key, a search, the visibility hint (`atRoot`) and
  `visible`; `currentNavigationSuiteType()` picks the look; screens learn through `LocalNavigationSuite` the insets of a
  bar over them, whether the suite shows the children (folders), and whether it hosts the search field.
- **One display** (`core:navigation:impl`, `NavigationSuiteDisplay`): the tabs' entries, the suite, the scenes (Material's
  list-detail from 660 of width, its list dragged between 260 and 540), the phone bar's decorator, back handling and the
  tab fade, for `shared` (items from the shell) and `:prototype` (sample destinations) alike. Since 2026-12-03 night; before, `shared` and
  the prototype each had a copy.
- **Android's bar in the top bar's style** (the developer: "в том же стиле с блюром как топ бар в кантрипикере с таким
  же разделителем"): the scene runs under the bar, and behind the bar lies the top bar's scroll edge effect mirrored
  (`ScrollEdgeEffect`, shared by both now: UIKit's blur mask, colour matrix, tint, a hairline at the bar's top); the
  bar's height reaches the scene as insets before the scene is measured, as in the recipe's branch.

| Where | Type | Navigation | Folders | Visible |
|---|---|---|---|---|
| iPhone | `TabBar` | UIKit's tab bar, the search as a `UISearchTab` | tabs in the chat list | at a tab's root |
| iPad | `TabBar` | UIKit's tab bar at the top, its sidebar (`.tabSidebar`) | in the sidebar while it shows, else in the list | always |
| Android phone (or a low window) | `Bar` | Material's `ShortNavigationBar`, the search a button and a screen | tabs in the chat list | at a tab's root |
| Android tablet | `Rail` | Material's collapsed `WideNavigationRail` | rail items | always |
| Desktop, web | `Sidebar` | macOS 27's column drawn by Compose ([top-bar.md](top-bar.md) §2.6) | rows of the column | always |

The bar or rail type follows Material's `NavigationSuiteScaffoldDefaults.navigationSuiteType` without the posture
(compact width or height: a bar). Apple's sidebar shows by default in landscape and hides in portrait; people can switch
either way ([Apple](https://developer.apple.com/documentation/uikit/elevating-your-ipad-app-with-a-tab-bar-and-sidebar)),
so the suite follows the sidebar's own visibility, not the orientation.

## 3. iOS: UIKit's bar from Compose

The root stays `ComposeUIViewController`. The iOS override (`SystemTabBarOverride`) makes the `UITabBarController` a
child of the controller that hosts Compose (`LocalUIViewController`) and lays its view over Compose's; a view around it
returns nil from `hitTest` where the tabs' empty content is, so those touches are Compose's. Not an interop view:
`UIKitViewController(placedAsOverlay = true)` wraps its view in CMP's `InteropWrappingView`, whose default hit test
would take every touch of a full-screen controller (read in CMP 1.12.1's sources). Compose's dialogs and sheets go into
CMP's layers view, which CMP adds under the window after it, so they cover the bar; whatever is drawn inside a scene
(another account's login) lies under it, so the suite takes `visible = false` then.

The bar's insets come from where UIKit puts them: the safe area of the selected tab's content minus the host's (on the
iPad Pro 11" in portrait 96 against 32: the floating bar of 44 and its margins), not `contentLayoutGuide`, which leaves
the floating bar out. `TopBarDefaults.windowInsets` adds them, so every bar under the suite keeps clear of it.

Tabs, groups and children are `UITab`s with empty controllers and unique identifiers (a group and its first child
share a key; equal identifiers crash the sidebar's diffable data source). Icons are `KotogramIcons` drawn into template
images, as the glass buttons do.

## 4. Badges and folders

- **The selected folder is the chats tab's root key:** `ChatListRoute(list: ChatList)`, TDLib's own class. Choosing a
  folder anywhere (the column, the rail, the iPad's sidebar, the tabs in the list) is `navigate(ChatListRoute(folder))`;
  the list's entry keeps one content key for every folder (`navigation(contentKey = …)`, adapted from Koin's DSL), so
  the screen stays and passes the new folder to its view model's `OnFolderSelect`. A rotation of the iPad and a restored
  process keep the folder with the stack.
- **A tab and a child are chosen differently:** the tab returns as it was left (`selectTab`), and a child replaces the
  tab's root (`navigate`). The suite reports them through `onSelect` and `onSelectChild`, as Material 3 gives each item
  its own `onClick`. One callback with a key check can't tell them apart: the main folder's key equals the tab's. Until
  2026-12-04 it couldn't, and "All chats" did nothing while another folder was open.
- **A feature contributes its tab** to the account's Koin scope as a `NavigationSuiteDestination` (the design system's
  contract: a key, whether it is the search, and a composable `item()` that builds its `NavigationSuiteItem`), as it
  contributes screens with `navigation<Route>`; `shared` takes them with `getAll` and orders them by an explicit list.
  The chats tab collects `ChatRepository.folderTabs()` (TDLib's `updateUnreadChatCount`, already reduced into
  `ChatsState`) into its badge and its folders. Until 2026-12-03 night a navigation-side model
  (`NavigationDestination`, `NavigationChild`, `NavigationBadge`) was mapped into the suite's items; it is gone.
- Badges render as each platform does: `UITab.badgeValue`, Material's `Badge`, the column's grey number.

## 5. Sizes

The desktop window's minimum is 576 × 480 (the column's 216 and one pane of 360; the height a guess to check on the
canvas). The list and its chat stand side by side from 660 of content width; the list starts 300 wide and is dragged between Telegram Desktop's 260 and 540, the chat keeping 360. The web page gets the same minimum as CSS
`min-width` and `min-height` on the body that `ComposeViewport` fills, the page scrolling below it [U: not run in a
browser].

## 6. Seen and not seen

Seen on 2026-12-03 and 2026-12-04 through `:prototype`, which ran the same shell over sample screens (deleted with its
`TEMP KTG-9` hooks on 2026-12-04; its reference material stays in the ignored `prototype/references/`): the desktop in JVM renders
(column, search results in the list's column with a chat beside, settings); the iPhone Air simulator, iOS 27.2 (the
glass bar with its badge and the search tab, the search's close button returning to its tab, the bar gone at a chat);
the iPad Pro 11" simulator in portrait (the floating bar at the top with the list's bar below it, two panes, the
sidebar shown through UIKit with the folders as a group); the Android emulator (the bar at a phone's tab roots only,
the search as a screen with its keyboard, the rail with the folders at 2560 × 1600).

Not seen: the real app on any platform (signing in wasn't tried); a finger; the iPad in landscape and choosing a
folder in its sidebar; iOS 18 to 25; the iOS back swipe; predictive back with the bar on a device; the desktop in a
real window after the port (only renders); the web; right-to-left; process death with a folder chosen.

## 7. Tab icons

**Decided on 2026-12-04: static icons after Telegram's** ("слишком много ньюансов тогда просто статичные иконки
сделаем на основе этих"). `KotogramIcons.TabChats` and `TabSettings` are the outlines of Telegram-iOS's static tab
images, `submodules/TelegramUI/Images.xcassets/Chat List/Tabs/IconChats.imageset/ic_tb_chats.pdf` and
`IconSettings.imageset/ic_tb_settings.pdf` (the images a tab shows at rest; its Lottie plays only on selection): each
PDF fills a rectangle through an even-odd clip path, which PyMuPDF read and a one-off script wrote as `fill(EvenOdd)`
paths, scaled from the PDFs' 30 to the icons' 24 grid. Rasterized PDFs and Compose's drawing match. The chats and
settings tabs use them on every platform; folders keep `Message` and `Folder`. UIKit's bar gets them drawn at 30 pt
(the developer's size, the PDFs' own), where the glyph is Telegram's to the point.

**Animation, looked into and set aside.** The tabs' Lottie files are in `submodules/TelegramUI/Resources/Animations/`
(`TabChats.json`, `TabSettings.json`; Lottie 4.8, 60 fps, about 0.6 s). Compose-drawn chrome could play them with
compottie. UIKit's `UITab` and `UITabBarItem` have no animation API, but on the iPhone Air simulator, iOS 27.2, a tab's
image views found in the bar's hierarchy did animate (2026-12-04, a spike since removed): `addSymbolEffect` bounced an
SF Symbol inside the Liquid Glass bar, and `animationImages` played 36 frames once. Each tab has two image views since
iOS 26, the bar's layer (`_UITabBarPlatterView`) and the selection lens's (`…SelectedContentView`), both under a
`_UITabButton`; the lookup relies on UIKit's private structure.
