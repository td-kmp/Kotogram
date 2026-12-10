# Handoff (2026-12-10)

For the next agent or machine. Durable rules are in [CLAUDE.md](../CLAUDE.md). This file is status: replace it when it goes stale.

## Where things stand

**2026-12-11: stories in the chat list's bar**, on `refactoring/KTG-13-architecture`, committed after `c89d550` (the top bar's commit) and pushed with it ([design/top-bar.md](design/top-bar.md) §2.1.1).
- **The developer's picks** (asked with options): Telegram for iOS's pull at the list's start (open past 65, closed above 61, a haptic tick), the same past the top with the wheel or trackpad on the desktop at smaller sizes, a tap that does nothing until the viewer exists, the account's own item always first with a "+". The title's indicator is Material's arc (`CircularProgressIndicator`), as Telegram draws its own there.
- **Built:** `StoryPeerList`, `StoryPeerListState`, `StoryPeerListTitleSlot` and `Modifier.storyPeerListScrollSource` in components; `ChatListViewModel.stories()` (own item, then the main list's chats with `PeerRepository.chat`), `StoryPeerRow`, `ChatActiveStories.storiesModel()` shared with the rows.
- **Checked:** the components' and chats' JVM tests (a placement loop in the title slot hung the chats' screenshot test until the slot stopped reading what it wrote), the iOS simulator compile, detekt. On the Android emulator with the developer's account: the folded story before "Chats", the band pulled open and staying open (My Story with "+", TATI), folded back by scrolling up. Release builds on the developer's iPhone Air (profile until 2026-12-17) and Samsung Galaxy S21 FE, both running. **Not tried:** the pull on iOS and the Mac (no touches in the simulator, no synthetic input on the developer's Mac), a press on the Mac's glass items in the band.

**2026-12-10, late night: `TopAppBar` after Calf, native glass actions, Telegram's icons**, on `refactoring/KTG-13-architecture`, not committed ([design/top-bar.md](design/top-bar.md) §2.1).
- **The developer's picks** (asked with options): Calf's public API with the navigation and the actions as one list of items for every platform; the bottom slot, the edge effect and the fold stay in the bar; on iOS a real `UINavigationBar`, on the Mac an own glass capsule; the name `TopAppBar`.
- **The component:** `TopAppBar(modifier, title, subtitle, navigationIcon: TopAppBarItem?, actions: List<TopAppBarItem>, windowInsets, scrollBehavior, style, content)`, `TopAppBarItem(label, icon, enabled, prominent, onClick)`, `TopAppBarScrollBehavior`, `rememberTopAppBarScrollBehavior()`, `Modifier.topAppBarScrollSource`, `TopAppBarDefaults`. The builder (`clickableItem`, `prominentItem`, `customItem`) is gone; the catalog's switches end its title.
- **iOS:** `SystemTopAppBarOverride`: a clear `UINavigationBar` added to the Compose host's view, as Calf adds its own, framed on the row; the items are bar button items in iOS 26's glass (`UIBarButtonItemStyleProminent` for the prominent one); the title stays Compose in the room a `titleView` of `UILayoutFittingExpandedSize` gets from UIKit, touches there go through.
- **macOS:** `MacTopAppBarActionsOverride`: the plain actions in `appkit`'s `MacGlassButtonGroup` (an `NSGlassEffectView` capsule with borderless buttons), the prominent one a `GlassIconButton`. **The band's clicks:** Nucleus's `NucleusTaoPassthroughView` in the title bar handed presses on overlays to Compose ([research/macos-title-bar.md](research/macos-title-bar.md) §3); our overlays now lift their clip view above the title bar (`NSView.raiseOverTitlebar`). A probe window showed AppKit's hit-testing; not yet pressed in the app.
- **Icons:** `Compose`, `NewStory` (new) and `Search` are Telegram for iOS's `Chat List` PDFs moved onto the 24 grid; the search field's small loupe is `Loupe`. At 3× against CoreGraphics' rendering of the PDFs: 0.4 to 0.8 of 255 on average (the old ones 44 to 58).
- **The FAB** hides while the current list last scrolled forward (`LazyListState.lastScrolledForward`); the own nested-scroll connection is gone.
- **Checked:** components (with `TopAppBarWindowBandTest`, `ScrollEdgeEffectTest`, `NavigationBarTest`) and chats JVM tests pass; components, chats, settings, catalog compile for the JVM, components, chats, settings for the iOS simulator; detekt is clean (the allowlist has `LocalTopAppBarOverride`, `LocalTopAppBarActionsOverride`); spotless fails only on `FolderTabs.kt` and `KotogramNavGraph.kt`, as before. Seen on screen, the developer's account: macOS 26 (the capsule with search and new story, the blue compose), iPhone 18 Pro and iPad Pro 11" portrait (Edit, the story item and the prominent compose in UIKit's glass), Android (the bar's icons, the FAB hiding on a swipe down and back on a swipe up, in the emulator).
- **Not done:** a press on the Mac's capsule and buttons in the band, a tap on the iOS items, the iPad in landscape, dark iOS, the catalog's screenshots (its top bar changed a little), the Mac capsule against a toolbar group by pixels.
- **Then, the same night** (the developer's calls): icons keep their line width at any size (`IconPainter`, "как Material Symbols"; Telegram's outlined lines marked `lineFill`; `IconPainterTest`), and the Mac's glass icons are drawn at the iPhone's 24 in 44 (seen on screen); Android's FAB is Material's filled `edit` (seen); the list's title animates its status as Telegram for iOS's `StoryPeerListComponent` (recorded on the iPhone simulator at 60 fps: the texts cross-scale from their leading edge, the indicator stays on it). **Open:** on iOS and the Mac the indicator is a native spinner, which Compose's fade and scale don't reach, so it leaves at the end; Telegram draws its own arc there. The laptop rows' mute slash is 1 wide now instead of 0.83.

**2026-12-10, night: the scroll edge effect and the chat list's top**, on `refactoring/KTG-13-architecture`, not committed ([research/scroll-edge-effect.md](research/scroll-edge-effect.md)).
- **The tabs over "Archived Chats":** the archive row arrives at index 0 after the rows, and `LazyColumn`'s key anchoring moves the list to index 1 (logged in the real app). The chat list now keeps its start with `requestScrollToItem(0)` when its first key changes at the start (`ChatListStartTest` fails without it).
- **The effect, after the developer's calls:**
  - It shows while content is really under the edge: the list's `canScrollBackward` for the top, `canScrollForward` for the bottom, no longer the nested-scroll offset.
  - At rest a bar draws its `containerColor`, which the caller sets to `Transparent` or the background (M3's `containerColor`).
  - The hairline goes with the effect.
  - The API is modifiers: `rememberTopAppBarScrollBehavior()`, `Modifier.topAppBarScrollSource(behavior, list)`, `Modifier.navigationBarScrollSource(list)`; inside, one `scrollEdgeEffect` modifier with its look from the theme. The bars' styles lost `edge*`.
  - Material's bar is translucent over each tab root; its height becomes the root's insets.
  - The iOS bottom is untouched.
- **Checked:**
  - `ScrollEdgeEffectTest`, `NavigationBarTest`, `ChatListStartTest`, the chat list's screenshot tests and the catalog's 71 screenshot tests pass.
  - components, chats, `shared` and the catalog compile for the JVM; components, chats and `shared` for the iOS simulator.
  - detekt is clean. spotless fails only on `FolderTabs.kt` (from `0b6e205`) and `KotogramNavGraph.kt` (the developer's edit in progress, a trailing comma).
  - On screen, the developer's account: Android phone at rest and scrolled, Android tablet, macOS.
- **Not done:** the effect's cost on a device (Haze at alpha 0 [U]), RTL.

**2026-12-10, evening: the bar in its host's slot, after Calf**, on `refactoring/KTG-13-architecture`, not committed ([design/navigation.md](design/navigation.md), the evening's section).
- **The developer's picks** (asked with options): the macOS glass bar split from its host with Calf's public API as the model, the bar a slot of the host (`AdaptiveScaffold(bottomBar = { AdaptiveNavigationBar(…) })`); the graph's installers read through composables, as AnilibriaRefresh's `koinNavSerializersModule`.
- **The component:** `NavigationBar(items, selected, onSelect, modifier, search, style)`: Material's bar, on macOS 26 the glass capsule over Telegram's fade (`MacNavigationBarOverride`), on iOS UIKit's tab bar controller with the search tab (`SystemTabBarOverride`). **The host:** `NavigationBarHost(bar = { NavigationBar(…) }) { … }` with `NavigationBarLayout(visible)` on each tab's root, docked by default and floating on macOS 26 and iOS (one bar over the root shown last). Bar and host talk through the internal `NavigationBarSlot`, as Calf's `LocalIosTabBarPadding`. Screens read `LocalNavigationBar` as before.
- **The graph in the UI:** `LocalAppGraph`, as the KotlinConf app; `NavEntries` is gone; `AppGraph.entryProviderInstallers` and `rememberEntryProvider`, `rememberNavSerializersModule`, `rememberDeepLinkMatchers` (`shared/di/AppGraphNavigation.kt`).
- **Found, not run:** the old host likely left the glass bar over a chat pushed on a narrow window. Compose keeps an unplaced node attached, and Nucleus hides only an overlay that is detached or clipped to nothing. The bar now hides itself under its own clip.
- **Checked** (the developer allowed builds): `NavigationBarTest` (the docked bar's taps; the floating host's insets, search and hiding) and `AppGraphTest` pass; `components` and `shared` compile for the JVM and the iOS simulator, `components`' `iosMain` metadata too; detekt is clean. spotless fails only on `FolderTabs.kt`, untouched here: two trailing commas missing since `0b6e205`. Not built: Android, wasm, `iosArm64`, `appkit`.
- **Seen on screen** (2026-12-10 evening, the developer's account, signed in by the developer on the simulators and the emulator): macOS 26 (the glass capsule over the list's column), the non-Mac look (a temporary `-Dkotogram.apple=false` in `PlatformInfo.jvm.kt`, reverted: Material's bar docked under the column), iPhone 18 Pro and iPad Pro 11" in both orientations (UIKit's bar with the search tab, in the list's column in landscape), Android in the Resizable emulator as a phone and as a 1920×1200 tablet (Material's bar under the column). The glass bar's hiding over a pushed chat was not tried.
- **Found on screen, not fixed:** the folders' tab row is drawn over the list's first rows (Archived Chats) on macOS, iPhone, iPad and Android; only the non-Mac desktop lays it out right. It is the chat list's top bar and its `FolderTabs` content (`0b6e205`), which this change doesn't touch: the list's top padding leaves the tabs out.

**2026-12-10: navigation simplified**, on `refactoring/KTG-13-architecture`, committed as `0b6e205` ([design/navigation.md](design/navigation.md), the 2026-12-10 section).
- **KTG-14 is dropped here:** `feature/KTG-14-crashlytics` was deleted, local and on origin (last commit `881ee4d`); crash reporting grew into the developer's own library, td-kmp/crashlytics-kmp, a separate project in progress.
- **The developer's calls on alpha05's findings:** `updatesOf` without a flow per class keeps the logic simple, and `AbstractTdClient` registering itself in its constructor is an accepted assumption; neither is filed. The Android build's `api_id` waits.
- **Navigation is AnilibriaRefresh's:** a `NavBackStack` per top-level route (`ChatsRoute`, `ChatSearchRoute`, `SettingsRoute`), `DefaultNavigator` after its `AnilibertyNavigator`, `LocalNavigator` kept, deep links through `ExternalUriHandler` and `DeepLinkListener` (no matchers or schemes yet), Material's list-detail scene without the own wrapper and its drag. Lifecycle's `dropUnlessResumed` replaces the own one.
- **One bar under the tabs' roots** (`NavigationBarHost`, `NavigationBarLayout`): Material's `ShortNavigationBar` by default, UIKit's tab bar on iOS over the root's frame (the list's column on an iPad, compact width trait, not run), and on macOS 26 a native glass bar (`appkit`'s `MacNavigationBar`: `NSSegmentedControl` in `NSGlassEffectView`, unread counts over it; the developer's call, not run). The own suite, its sidebar, rail and the iPad's folder groups are gone.
- **Folders** are a pager under the design system's `TabRow` (InfinNews' indicator on Material's `tabIndicatorLayout`); `ChatListViewModel` (folders, archive, connection) and `ChatListPageViewModel(list)` (rows) after iOS's controller and nodes; the archive is `ArchiveRoute`. **Settings** are a list pane.
- **`shared` as AnilibriaRefresh's `shared-ui`:** `KotogramApp`, `KotogramAppState` and its holder (`AppGraph.appState`), `AccountRoute`, `AccountViewModel`, `SplashScreen`, `navigation/` (`KotogramNavGraph`, `TopLevelRoutes`, `NavEntries`); `root/` and `App` are gone.
- **Checked** (the developer allowed builds): the JVM tests of navigation impl, components, chats, auth and `shared` (`AppGraphTest` on real TDLib) pass; `jvm-app`, `android-app` (debug Kotlin), `shared` for the iOS simulator, `appkit` for macOS and `web-app` for wasm compile; spotless and detekt are clean (the allowlist has `LocalNavigationBar`, `LocalNavigationBarOverride`, `LocalTabBarSlots` instead of the suite's).
- **The desktop app ran** (`:jvm-app:run`, the developer's account) after a fix: the pager asked its key for a folder before the folders reached the list (`IndexOutOfBoundsException` in `ChatListScreen`, the developer's crash too), so it has no own key and takes a page by `getOrNull`. No exception in the run, which the developer closed. The window wasn't captured: this process has no Screen Recording permission (`screencapture -l` fails).
- **The macOS bar follows Telegram for macOS** (`main.tabbar.loom`, `LiquidGlassView`; [licensing](licensing.md)): the capsule's geometry, equal slots, the badge, the glass's tint and the fade under the bar, on public AppKit. Their selection lens is ported too (`appkit`'s `lens` package, private CoreAnimation behind a runtime check, a pill without it): it lifts on a press, follows a drag between tabs and drops on release. One bar serves every tab, owned by the host and placed over the root shown last, so its lens travels on a change of tab (a bar per root started each tab with its selection in place). The bar hugs its tabs at Telegram's slot as measured on the developer's screenshot (121 px at 2x, about 60 points); the resting selection is the slot, as Loom's `TabGroup` (`LoomTabGroupLayout.selectionFrame`), the main bar's real code in the `packages/Loom` submodule (TelegramMessenger/Loom, MIT), not `GlassSegmentView`'s lens the port followed, and the tab row's indicator undoes the row's own centring (Material centres the indicator in the selected tab; our pager offset placed it absolutely). Compiled, spotless and detekt clean. The first run had no lens: Kotlin/Native gives null for a class cast to `NSObjectProtocol`, so the runtime found no class and the pill stood in; a class is now messaged through its pointer (`interpretObjCPointer`). `appkit`'s new `macosArm64Test` (`LensRuntimeTest`) checks that the runtime and a surface build where the system has glass, and passes on this Mac (macOS 27.2). Two later runs died of SIGTRAP in the lens's delayed release: it kept the pill's `CGColor`, a pointer the `NSColor` owns, and the next `setColors` freed it; the lens now keeps the `NSColor`. The lens grows past the capsule as Telegram's: the glass is its sibling under an unclipped container (`GlassSegmentView`'s layout), and its views drop `clipsToBounds` as `LiquidGlassLensView`; Nucleus's overlay clip view masks only where Compose clips the bar. At the developer's choice the lifted lens is two-tone, which Telegram's main bar is not (its portals are untinted, the icons' colour follows the nearest tab): the icons are the accent under the lens and the text colour outside it, through `LiquidGlassLensView`'s `lensedTintColor`/`unlensedTintColor` (ported as `LensContent` and `LensPortal`'s `colorMatrix`), which the runtime now checks for.
- **A resize crash, found and worked around** ([research](research/compose-lookahead-alignment-npe.md)): a Compose UI 1.13 bug, a node moved out of every `LookaheadScope` throws on its next alignment line read; Navigation 3 moves the list's entry from Material's pane scaffold (a `LookaheadScope`) into a single pane when the window narrows. The tabs' `NavDisplay` sits in a `SharedTransitionLayout` again (as before today), which keeps a lookahead root. Reproduced and checked in a JVM test, not filed upstream.
- **Not seen:** the bars' native sides on any platform, the pager, the iPad's bar; `iosArm64` and the wasm link weren't built.

**2026-12-09: tdlib-kmp `1.8.71-1.0.0-alpha05`**, on `refactoring/KTG-13-architecture`, pushed with its PR open; the developer doesn't merge it yet. The log is in [design/architecture-rework.md](design/architecture-rework.md) §13 ("tdlib-kmp alpha05").
- **The account's client is `AccountClient`, Kotogram's own `SuspendTdClient`** (the developer's call). Its `onUpdate` applies each update to its nested store, `AccountClient.Store` (was `AccountStore`), on TdLib's thread, in TDLib's order, as Telegram X's `Tdlib` and its nested `ClientHolder`. The store's `Unconfined` collector (the #18 workaround) is gone. The graph makes the client in the account's scope, so `AccountGraph.Factory.create` takes only the id.
- **Nullable fields from the new generator:** `forwardMessages` and `resendMessages` return `List<Message?>`; the rest drop nulls. A null `LanguagePackString.value` counts as `Deleted`.
- **Bots only:** `setMessageReactions` and `giftPremiumWithStars` are gone from the repositories. Nothing called them.
- **Sign-in:** `setAuthenticationPhoneNumber` sends the stored login tokens and allows missed calls, as Telegram X; #14's workaround is gone.
- **List and detail are Material's** (the developer's call): `adaptive-navigation3` 1.3.0 (JetBrains, every target) replaces the recipe's `ListDetailScene`. `rememberListDetailPanes` gives `rememberListDetailSceneStrategy` Kotogram's directive (two panes from 660 of content width, the list 300 wide, no spacer, no auto focus) and back by `PopLatest`; `tabEntryProvider` turns a feature's `ListDetailPanes.list(placeholder)`/`detail()` into Material's panes with the tab as the scene key, so the chats and the search stay two scenes. The list's width is dragged with `PaneDragHandle` (Material's `VerticalDragHandle` for now) between Telegram Desktop's `columnMinimalWidthLeft`/`columnMaximalWidthLeft` (260, 540), the chat keeping 360: Material's expansion has no limits, so `consumeDragDelta` cuts the drag. The placeholder is chats' `ChatPlaceholder`. Not committed; not run on a device or the desktop.
- **Feature screens through DI** (the developer's call): each feature contributes an `EntryProviderInstaller` (its entries and its keys' `SerializersModule`) into `AppScope`, and `shared`'s `NavEntries` collects them, as nav3-recipes' modular navigation and Koin's `koinEntryProvider` before. The tabs, their order, badges and chat folders are the shell's (`topLevelNavItems` over `AccountShellViewModel.chatFolders`), as NiA's `TOP_LEVEL_NAV_ITEMS` and `NiaAppState`; `NavigationSuiteDestination` and the features' destinations are gone, and `ChatFolderEntry`'s unread helpers moved to `core:telegram:api`. The apps weren't run.
- **Sign-in steps** (the developer's pick: Telegram X): `AuthScreenState` holds the entry, TDLib's step and whether back hid it; pure transforms in `AuthScreenStateExt.kt` (`withAuthorizationState`, `back`, `withMethod`) replace `dismissedStep`, `firstStep` and the combined inputs. Every TDLib authorization update shows its step, as Telegram X's `MainActivity` navigates on each `updateAuthorizationState`, so `UnauthorizedAuthRepository.authorizationState` now emits the current state and then every update, an unchanged one too (TDLib sends one per `AuthManager::update_state`). The phone screen's `isSubmitted` → `onSubmit` → `OnEntrySubmitted` chain is gone. `LoginEntry` stays: it carries the method and a typed number across `restartAuth`, which makes a new sign-in graph. Not committed; the apps weren't run.
- **Root navigation** (the developer's picks, [research](research/root-navigation.md)): `RootNavStateHolder` computes `RootNavState` (`Splash` or `Ready` with the routes) outside the composables, Android's splash holds on `Splash`, and the root is a Navigation 3 `NavDisplay` over `RootRoute.Authorized`/`Unauthorized`; a sign-in over an account is a route above it, cancelled by back. `AppGraphTest` checks the first start's routes. Not committed. Not run: the apps (adding an account and cancelling it by back, the crossfade).
- **How sessions show our client** (2026-12-09). The client sends only `device_model`, `system_version` and `app_version` (`initConnection`); the server fills `platform` and `app_name` from the `api_id`'s registration on my.telegram.org, which can't be changed. The old registration is Android, so every session said Android. A new one, Other, on a second number, gives an empty `platform` (seen as a double space in Telegram macOS's session line). Icons are then chosen per client: TDLib `AccountManager.cpp:44-108`, Telegram iOS `ItemListRecentSessionItem.swift:118` (it checks Android only in `platform`), Telegram Android `SessionCell.java:322` (an empty `platform` falls back to `system_version`; no Linux icon), Telegram Desktop `settings_active_sessions.cpp:167`.
  - `system_version` is now left empty, so TDLib detects it (`td_api.tl`: "If empty, the version is automatically detected"; `uname.cpp:62`: "macOS 27.2.1", "iOS 26.1", "Android 16", "Windows 11", the distribution's `PRETTY_NAME`, the OS from the web's user agent).
  - `device_model`: the Mac's name and chip from `system_profiler`, as Telegram Desktop's `DeviceModelPretty` ("MacBook Pro M1 Pro"); the browser and its major version on the web (my own parsing); unchanged on Android and iOS.
  - Not decided: the Android build on the old Android `api_id`, so Telegram iOS shows an Android icon (two key pairs in BuildKonfig).
- **Platform bindings are in the graph** (the developer's picks, design §13): per-platform containers and `@ContributesBinding` on platform classes, as the KotlinConf app; no `expect` function feeds the graph and the own `PlatformContext` is gone. Former utilities: `DataStoreFiles`, a `FileSystem` binding, KotlinCrypto's `CryptoRand`, `@ProxiesSupported`, `@SecureStorageLocation`, media's `TdlibFileSource`. Not committed yet.
- **Checked:** every JVM test (impl 279, shared 6 with `AppGraphTest` on real TDLib, auth 88, chats 13, resources 30, media 3, navigation 5, components 42). `shared` compiles for Android, the iOS simulator and `iosArm64`, `web-app` for wasm, `android-app` and `jvm-app` compile. spotless and detekt are clean.
- **Not run:** the desktop app and the apps on Android, iOS and the web.
- **Findings in tdlib-kmp alpha05** (nothing filed):
  - The receive loop never stops: `TdReceiver.loop` goes on with `receive(1.seconds) ?: continue` after the last client closes, and `receivers` keeps every `TdLib`. `jvm-app`'s shutdown hook (`closeAll`) stays for TDLib's own rule (`td_json_client.h`: every client closed before the process ends, as its Java example waits for `authorizationStateClosed`), no longer as the workaround for a JVM that crashed inside `td_receive`: the loop is always there now. `AppGraphTest`'s JVM exited cleanly with real TDLib after `closeAll`; the desktop app wasn't run. In tests, each `FakeTdLib` keeps a thread polling for the life of the JVM.
  - `updatesOf` lost alpha04's flow per class. Every `updatesOf` collector now wakes for every update. In alpha03 the developer measured 0.3 s of CPU against 4 s over 200000 updates with 40 idle `UpdateFile` collectors (below, KTG-9's notes), and `DefaultFileRepository.file` opens one per file on screen.
  - `AbstractTdClient` registers itself in its constructor. If its job is already cancelled, it sends `Close` at once, and `onUpdate` can run before a subclass's fields are set. That is rare: a graph would have to be made in a cancelled scope.
- **Open:** whether `AccountClient.updatesOf` gets a flow per class back (above).

**2026-12-08: KTG-13, the architecture rework**, on branch `refactoring/KTG-13-architecture`. It was pushed on 2026-12-09 without a PR, for the developer to go on from another machine (its setup is in KTG-9's notes below). The design and the log of every step are in [design/architecture-rework.md](design/architecture-rework.md) §13. The KTG-12 notes below describe the parts KTG-13 replaced.
- **DI is Metro** (`47ba269`): an `AppGraph` per platform, an `AccountGraph` extension per TDLib client with sign-in in it, metrox ViewModels, and NiA-style entries functions. Koin is gone.
- **Order** (`25372c4`): updates are applied inline on tdlib-kmp's receive loop, so every earlier update is in the state when `send` returns (G2).
- **The store has no action log** (`aa7c519`, `6a13aaa`):
  - reducers are `when`s folded in a fixed order;
  - own writes are named transforms of a slice in its reducer file, applied with `store.update`;
  - followers read `updatesOf`, or `client.updates` where they need TDLib's order across classes;
  - pending events are acknowledged state.
- **Asked values** (`7cde00a`) come through `cached` as `Flow<Loadable<T>>`. Answers fill pushed values only when absent (G3).
- **Lists live in the store** (`90ee7e1`): `ListSlot` maps in typed slice fields while a `PagedContext`'s flows are collected. Paginator is gone. The chat list's order is built from the last read with one move (`f718a9a`, measured).
- **The download manager's state** is a `files` slice (`4abe6db`).
- **Registry recovery** (`0a84afb`): a damaged registry no longer deletes accounts. Unnamed directories are opened and adopted or deleted by what TDLib says.
- **Push registration** is `DeviceTokenRegistration` (`d6ef3cc`).
- **Orbit is gone** (`5a12c19`): plain ViewModels with `StateFlow` and `stateIn`.
- **Accounts** (`1ee44fa`, §3's structural part, done at the developer's call):
  - `Accounts` replaces `SharedAccountContext`, `TdlibInstances` and `ManagedCleanupAccounts`. Its state is confined to one dispatcher of parallelism 1.
  - The registry is `DataStore<AccountRecords>` with pure transforms (`extensions/AccountRecordsExt.kt`), so `AccountManager` is gone.
  - A graph starts itself with `@OnGraphInit` (`AccountStartup`, `AccountDatabase`).
  - The log-out token is `options.authenticationToken`, so `FutureLoginTokens` is gone.
  - Deviations from the draft are logged in §13: an existing user's new session sends `LogOut`, `Account` keeps its user id, and `ManagedOperation` keeps its name.
- **After a run on the developer's own data** (§13):
  - The log-out follows TDLib (`8249897`). A record is marked only on TDLib's `LoggingOut`, and a mark TDLib contradicts with `Ready` is dropped. A stale mark from a build before KTG-11's close fix had logged a valid session out.
  - Compottie no longer crashes the chat list after a fresh sign-in (`5de8adf`).
- **Measured and left:** the reducers' fold costs 1.4–2.2 µs per update on the JVM, against 0.71 µs for the old route table. A router `when` wins it back if wasm or a phone shows a problem.
- **tdlib-kmp issues filed** for the developer to look at: [#18](https://github.com/td-kmp/tdlib-kmp/issues/18) (answers aren't ordered with later updates; G3 keeps that safe), [#19](https://github.com/td-kmp/tdlib-kmp/issues/19) (the receive loop runs in `GlobalScope` on `Default`), [#20](https://github.com/td-kmp/tdlib-kmp/issues/20) (`updates` has no replay). All three are answered in alpha05 (above).
- **Checked:** every target compiles. The JVM tests pass: impl 278, components 42, shared 6 (with `AppGraphTest` on real TDLib), auth 88, chats 13, resources 30, navigation 5, media 3. spotless and detekt are clean.
  - The desktop app (`run-desktop`, no sign-in) started into the QR sign-in, stopped through its shutdown hook, and resumed the same sign-in in the same directory on the next start.
  - Not run: switching and adding accounts by hand (they need signed-in accounts), Android, iOS and the web as apps.
- **Open:**
  - Compottie's cache keeps 10 animations, as its own default does, so a chat list with more animated emoji parses again those that scroll back. Not measured.
  - A sign-in cancelled just as TDLib reports `Ready` gets `Destroy` (`Accounts.close`), which leaves its session on the server. Rare and not handled.
  - Not decided: reporting Compottie's snapshot problem upstream.
- **Next:** KTG-14, Crashlytics on every platform, on `feature/KTG-14-crashlytics` off this branch (dropped on 2026-12-10, above).

**2026-12-07: KTG-12, `core:telegram` after its review**, three passes, merged into `main`
([PR #6](https://github.com/td-kmp/Kotogram/pull/6)):
- **Store, strict Redux** (the developer's picks): `AccountStore` folds TDLib's updates and this account's own
  `AccountAction`s through `Reducer`s written in Redux Toolkit's `createReducer` style (`reducer(slice, with) { on<A>
  { … } }`, `accountReducer { }`, `onMessageChange`); a repository writes only by `store.dispatch`, and
  `AccountStore.update` is gone. Only the store reads `TdClient.updates`; the rest read `store.changes` or
  `actionsOf<T>()`, as RTK's listener middleware. The store lives in the sign-in's scope too, as iOS's
  `UnauthorizedAccountStateManager`. Pending messages, the connection state and `is_premium` are slices now. States are
  data classes of `StoreState`, compared by identity; `AccountStore.view`, `stateView`, `askedView` and `me` read it.
- **Paged lists are contexts** (the developer's pick): a list iOS keeps as a context is a `PagedContext` over Paginator
  10.4.0's `CursorPaginator` (`CursorPagedContext`, made by `pagedContext`, `offsetContext` or `listContext`), held by
  the screen and closed with it. It follows the account through events on `store.changes`: `on<A>` (Paginator's
  `CursorReactiveEvent`s), `onFirstPage` (iOS's `toggleStarGiftsNotifications`), `onRefreshHead` (iOS's
  `StarsTransactionsContextImpl`) and `ListChange.arranging` (the loaded items set anew, as iOS's contexts do). Ported
  on the way: `PeerStoryListContext` (a story takes its place by pins, then date; an album asks its stories again when
  they change), and `ProfileGiftsContext`'s order after pinning and after hiding a pinned gift. `PagedListLoader`,
  `PageLoader`, `ViewedEntries` and the lists' slices are gone; `PagedList` stays for lists TDLib keeps itself.
- **History** is a `MessageHistoryContext`, paged both ways from its anchor (`HistoryCursor.Opening`, `Before`,
  `After`); its first page is what the window loaded before.
- **One-shot events** (`callSignalingData`, `storyPostResults` and four more) wait in `BufferedEvents` (a channel of
  64 that drops the oldest) until something collects them; their repositories bind `ManagedOperation`.
- **Message history:** TDLib counts `from_message_id` itself in a negative offset (`OrderedMessage.cpp:397-403`), so a
  window around a message asked for one too few later ones and took itself for the chat's end. The rule now lives in
  `MessageHistorySource` (`around`, `laterThan`, `earlierThan`), and `FakeTdLib.pageOf` pages as TDLib does. Scheduled
  messages stay out of a window and out of a topic's last message, as iOS keeps them in namespaces of their own.
- **Reading as iOS** (the developer's pick): `MessageHistoryRepository.installInteractiveReadMessagesAction`. A history
  reads nothing; the screen installs the action while it can read and shows the end
  (`ChatHistoryListNode.updateReadHistoryActions`), and views what is on screen itself.
- **Accounts:**
  - an instance TDLib can't open keeps its files; only a wrong key (401) starts the database over, as iOS's
    `SqliteValueBox` recreates it. A second copy of the desktop app used to delete the running one's account;
  - at a cold start the current account is published first and alone, the others together
    (`SharedAccountContext.swift`), so another account no longer flashes as the primary one;
  - `AccountLoggedOut` keeps TDLib's log out as iOS's `Account.loggedOut`, however fast the instance closes;
  - the device key is written atomically, and Android replaces it only when it can't come back (no file, no wrapping
    key, a bad tag); a Keystore that fails for now leaves the accounts closed for this run.
- **Chat list** (the developer's pick): `ChatListRepository.chatList(list, count)`; the screen starts with 50 chats,
  as iOS's `.initial(count: 50)`, and asks for 50 more at the end.
- **Also:** `updateMessageContainsUnreadPollVotes`, `updateMessageEphemeralContent` and `updateFileGenerationStop` are
  handled; a part download another `downloadFile` took over (TDLib's 200) is asked again; stories removed from an
  album leave its list; `OpenChat` and `OpenGiftAuction` no longer leak when cancelled.
- **Second pass** (what the first one skimmed, each part against iOS, Telegram X, Web A or TDLib):
  - a cipher that fails for now no longer costs the Mini Apps' secure storage: only data its key doesn't open is
    corrupt, as in DataStore's `AeadSerializer`; a Keystore, Keychain or secret store that fails fails the call and
    keeps the file. DataStore's OPFS storage calls any failed read corruption, so the web's handler throws such a
    failure again;
  - the desktop's secret stores give nothing only for a missing item (`errSecItemNotFound`, `ERROR_NOT_FOUND`, a
    lookup without a `GError`) and throw otherwise, so a locked store no longer replaces the key; the macOS item is
    updated in place, and a stored key of the wrong size is made anew;
  - iOS makes the storage key only when the Keychain has none, and releases the tag and errors it created;
  - a proxy TDLib refuses leaves the one before on: only disabled proxies are removed, as Telegram X's
    `cleanupProxies`; before, every proxy went and the connection was direct;
  - a device key file that can't be read keeps the accounts closed for the run instead of ending the app; account
    directories that can't be listed or deleted are logged, as on the web;
  - on the web every awaited promise goes through `awaitJs`: kotlinx-coroutines' `await` turns a rejection into a plain
    `Exception`, so no `catch (e: JsException)` caught one. The stream worker claims a page it doesn't control, as
    after a hard reload, and the page gives up after 3 s, as Web A;
  - a chat whose active stories have order 0 stays out of the story list (`td_api.tl`, `StoryManager.cpp`).
- **Checked:** 250 JVM tests of `core:telegram:impl`, 13 of `feature:chats:impl`, `shared`'s `KoinGraphTest`,
  spotless, detekt; `core:telegram:impl` compiles for Android, wasm and the iOS simulator, `shared` for the JVM (the
  second pass also built `core:platform` for macOS, Linux and Windows). **Not run:** the app, the Keystore's and the Keychain's paths on a device,
  the web in a browser.
- **Open from the review:**
  - every history window closes and opens its chat again (iOS keeps a peer polled for the screen's life);
  - `prefetchFile` and `downloadFilePart` aren't counted when the last waiter of `downloadFile` cancels;
  - a file generation can't resume after a restart (the source is only in memory);
  - on the web `status()` shows a file moved into OPFS as not downloaded;
  - a push at a cold start goes to the accounts ready first, not to its receiver;
  - 58 of 202 update types are handled nowhere, 27 of them for bots only; among the rest Saved Messages topics, quick
    replies, a bot's pending messages, `updateServiceNotification`, `updateOwnedGramCount`, `updateChatJoinResult` and
    `updateStickerSet`. A notification's sound id is dropped;
  - a 406 is `Silent`, and the server sends `UPDATE_APP_TO_LOGIN` as one, so `AppOutdated` never comes; the text would
    arrive as `updateServiceNotification`;
  - two local edits of gift lists differ from iOS's contexts: a resale price and a bought gift in the seller's list;
  - a context counts what joins or leaves past its loaded part, where iOS's story lists take `max(total, items)`; a
    story deleted outside an album's loaded part leaves its count as it was;
  - **Paginator 10.4.0** (a finding, nothing filed): a reactive `Removed` that empties the only page drops the page and
    `snapshot()` emits nothing, and `refreshAll` to an empty answer never shows `Empty`, so the screen keeps the old
    items. `CursorPagedContext` starts such a list over (`restart`) instead of passing `Invalidate` on;
  - nothing handles an exception out of a `launch`, which ends the app on Android and iOS;
  - that a failed `SecKeyCreateDecryptedData` with the key at hand always means other data isn't checked on a device;
  - **tdlib-kmp** (issues filed 2026-12-07, to go into one of its releases):
    [#14](https://github.com/td-kmp/tdlib-kmp/issues/14) fields documented "pass null" in classes are generated
    non-null. TDLib sends a draft that replies without a quote with `quote: null`, so such a chat's `updateNewChat`
    doesn't decode and the chat never reaches Kotogram; a plain photo or video, a reply without a quote, send options and
    the phone number's settings (login tokens) can't be built.
    [#15](https://github.com/td-kmp/tdlib-kmp/issues/15) `Messages.messages` is a nullable list, not a list of nullable
    messages, so `getMessages` with a missing id and a partly failed `forwardMessages` don't decode.
    [#16](https://github.com/td-kmp/tdlib-kmp/issues/16) `@param_description` isn't parsed.
    [#17](https://github.com/td-kmp/tdlib-kmp/issues/17) an update that doesn't decode is dropped without a trace;
  - a sole account that can't be opened still shows the splash; iOS's three failed opens before a wipe aren't ported,
    as TDLib gives no errno;
  - 242 `.map { }` over `Ok`, and `Update*` classes used as models in the api.

**2026-12-07: KTG-11, sign-in and close fixes** (`bugfix/KTG-11-sign-in-scope`):
- **The sign-in and the account are separate roots**, as iOS's `UnauthorizedApplicationContext` and
  `AuthorizedApplicationContext` (`AppDelegate.swift:1571-1590` at `4334a02`). The sign-in's root showed the chat list on
  `Ready` inside `sign-in-N`, where `ChatListViewModel` isn't (`NoDefinitionFoundException`); now its root is always
  `AuthRoute` and the account's always `ChatListRoute`. `AuthViewModel` keeps its last step on `Ready` until the account
  takes over; `toRoute()` and `Navigator.setRoot` are gone.
- **Closing the app no longer logs out.** `SharedAccountContext` took `Closing`/`Closed` for a log out, so the shutdown
  hook's `Close` marked the account `LoggedOut` and the next start sent `LogOut`; the sign-in in progress was dropped the
  same way. Only `LoggingOut` counts now: TDLib's `Close` never passes it (`AuthManager::on_closing`).
  `TelegramTestRuntime` gives the DataStores their own scope, so a test can restart in one process.
- **Open:** a failed `setTdlibParameters` (`TdlibInstances.initialize`) now leaves its record until the next start.
- **Checked:** the jvm tests of `core:telegram:impl` (233), `core:navigation:impl` and `shared`, spotless, detekt.
  **Not run:** the app itself (sign in, quit, start again).

**2026-12-07: KTG-10, build-logic**, merged into `main` ([PR #4](https://github.com/td-kmp/Kotogram/pull/4)), as NiA
and InfinNews, the convention plugin after tdlib-kmp's `tdlib-library` (CLAUDE.md, Build):
- `build-logic/convention` with `kotogram.kotlin.multiplatform`, `kotogram.kotlin.jvm`, `kotogram.android.application`
  and `kotogram.lint`; every module's build file lost its SDKs, toolchain, namespace, hierarchy, preview and common test
  dependencies (27 files, about 400 lines).
- The hierarchy is now one for all: `nonWebMain` and `skikoMain` come from the template.
- Compose's tests no longer take `compose.desktop.currentOs`, deprecated in CMP 1.13 (the plain artifacts carry every
  OS); the apps still do, for Nucleus's packaging.
- A workaround keeps NNA's bridges in the native target's source set: NNA puts them into `nativeMain` once that exists,
  and K2 compiles it apart from the code they call.
- The KTG-9 branch is deleted here and on GitHub.

**2026-12-07: KTG-9 merged into `main`** ([PR #3](https://github.com/td-kmp/Kotogram/pull/3)), to go on from another
machine:
- **Today:** files on the web as tdweb keeps them, picked files through FileKit's `PlatformFile`
  (`FileRepository.inputFile`), streaming (`downloadFilePart`; on the web `streamUrl` with a service worker), and paged
  lists that leave the store with their last viewer ([research/web-files.md](research/web-files.md)).
- **td-pack:** this Mac's `main` was stale (2026-10-18); it now follows GitHub (`df597dc`, tvOS and watchOS included),
  and the old local commit is on `backup/trim-web-comments`. TDLib is still 1.8.71: no 1.8.72 on 2026-12-07, and
  `master` is 12 fixes past td-pack's `fb93d53`.
- **On another machine:** `local.properties` needs `telegram.api.id` and `telegram.api.hash` (never in git); JDK 25;
  run `kotlinWasmUpgradeYarnLock` only after changing an npm dependency.
- **Not run yet:** today's web work in a browser (the OPFS cache, uploads, the stream worker) and uploads on a device.
- **Next, the developer's pick:** the later stages of `telegram-core.md` (boosts and statistics, business, communities,
  folder links, direct messages topics, welcome messages) or the native modules (the calls' media engine, TON
  signing). Still open from before: folders and badges §8, store billing in the shell, the device checks of stage 7.

**2026-12-05, evening: `core:telegram`, stage 1 (accounts)**, committed on `feature/KTG-9-chat-list` after the upgrade:
- **Upgrade:** Kotlin 2.5.0, tdlib-kmp `1.8.71-1.0.0-alpha04` (TDLib 1.8.71), serialization 1.13. A `Workaround:` puts
  IntelliJ's coroutines fork on NNA's parser classpath.
- **Built from scratch after iOS:**
  - persisted records (`AccountManager`, `AccountRecord` with attributes, `AuthAccountRecord`, stored login tokens);
  - `TdlibInstances`;
  - `UnauthorizedAccount` and `Account`;
  - `SharedAccountContext`, which implements `AccountRepository`;
  - `ManagedCleanupAccounts`, `UnusedAccountDirectories` and `FutureLoginTokens`;
  - `TelegramError`.
- **Research and design:** [research/core-telegram/01-accounts.md](research/core-telegram/01-accounts.md).
- **Removed:** `core:account`. The old feature `data` modules run on the new runtime until their areas move.
- **Fixed in stage 2:**
  - the sign-in's `UnauthorizedAccountScope` is independent: `linkTo` doubled root definitions in `getAll`;
  - a log out's token is stored before its record goes (`FutureLoginTokens.awaitClosed`), as iOS does; under load
    the token was lost.

**2026-12-05, night: `core:telegram`, stage 2 (connection and presence)**, committed without web proxies
([research/core-telegram/02-connection.md](research/core-telegram/02-connection.md)):
- **The developer's decisions:**
  - a feature is `api` plus `impl` only;
  - connection, language and media go into `core:telegram` whole;
  - the app shell feeds the foreground;
  - `core:resources` builds UI strings over `core:telegram:api`;
  - online as iOS: the primary, plus the sign-in for its connection;
  - 30 s idle on the desktop;
  - proxies in this stage, kept in `app.preferences_pb`;
  - web proxies on Android and iOS;
  - switching by hand;
  - iOS's names.
- **Built:**
  - `ApplicationBindings` (iOS's `TelegramApplicationBindings`), fed by each shell:
    - Android: `ProcessLifecycleOwner` resumed;
    - iOS: `UIApplication` notifications;
    - desktop: the window active plus 30 s idle;
    - web: the window's focus.
  - `SharedWakeupManager` and `AccountPresenceManager`: TDLib's `online`.
  - `NetworkTypeManager` over each platform's monitor (`core:platform:*` on the desktop), and `ManagedNetworkType`,
    which sends the type before the first request, on every change, and at the front if the instance isn't ready.
  - `NetworkRepository.networkState`.
  - Proxies:
    - `ProxySettings` (iOS's) with TDLib's `Proxy`;
    - `ProxyRepository`, with pings as `ProxyServersStatuses`;
    - `ManagedProxySettings`, which keeps only the active proxy in each instance.
  - The chat list delays a state after ready by 0.3 s, as iOS's `ChatListController` does.
  - `feature:connection` is gone.
- **Checked:**
  - 31 JVM tests in `core:telegram:impl`, green under full CPU load;
  - spotless, detekt, `KoinGraphTest` on real TDLib, iOS, wasm, Android and the desktop compile.
  - Not run on a device.
- **Web proxies (the carrier, §10), committed as `65bef57`:**
  - `core:telegram`'s `ManagedWebProxyCarriers` does the TDLib side;
  - `shared` hosts the web views: Android `WebView`, iOS `WKWebView`, desktop Nucleus `composewebview`, each with the
    relay's hardening;
  - on this Mac the desktop carrier went both ways on a real HTTPS page;
  - Android and iOS compile only;
  - a whole connection needs a relay.
- **The sign-in in progress is back inside `SharedAccountContext`, as on iOS.** A linter never reshapes an entity
  (`CLAUDE.md`).
- **Next:** stage 3, localization (below).

**2026-12-05, late night: `core:telegram`, stage 3 (localization)**, committed
([research/core-telegram/03-localization.md](research/core-telegram/03-localization.md)):
- **The developer's decisions:** build all of iOS's `TelegramEngine.Localization` (the settings' list, preview and
  removal, and the data of the after-login offer; screens later); "seen" once for the app, as Telegram X; a root
  `LocalizationRepository` plus scoped `SuggestedLocalizationRepository` and `CountryRepository` with iOS's method
  names; `LanguagePack` and `LanguageState` kept.
- **What moved:** `feature:language:*` is gone. The language, the suggestion and the countries live in
  `core:telegram`'s `localization` package; `core:resources` maps `LanguageState` to `Localization` itself; the
  `LocalizationSource` port is gone.
- **Behaviour** stays as decided in November ([design/localization.md](design/localization.md)); a tap on
  "Continue in …" now also marks the suggestion seen, as iOS's splash.
- **Next, the developer's list:** the chat list, forums and topics, messages, file downloads with and without
  progress, the image loader through Koin, background downloads and sending (WorkManager), checked against iOS.

**2026-12-06: `core:telegram`, stage 10, part 1 (what a chat sends)**, committed (`b2f5e94`)
([research/core-telegram/10-chat.md](research/core-telegram/10-chat.md)):
- **The developer's decisions:** stage 10 in five parts, one commit each (what a chat sends; secret chats; a message's
  actions; the chats' methods; gifts without buying Stars); narrow repositories by area with TDLib's request names; the
  device's side (recorders, the waveform, the location, the address book) with the chat screen. Part 1: GIFs inside
  `StickersRepository` as iOS; lists as live views asked again when TDLib's ids change; contacts as a view of the store.
- **New:** `StickersRepository`, `LiveLocationRepository`, `PollRepository`, `ContactsRepository`,
  `MessagesRepository.sendInlineQueryResultMessage`. Sending any content was already `sendMessage`.
- **Part 2 (secret chats):** `SecretChatRepository` (a secret chat from the store, iOS's `mostRecentSecretChat`, creating
  and closing). The self-destruct timer waits for part 4, opening self-destructing content for part 3, the key's
  picture for the UI. TDLib 1.8.71 has no request for a screenshot notice.
- **Part 3 (a message's actions):** `ReactionRepository`, `PinnedMessageRepository`, `TranslationRepository`,
  `TranscriptionRepository`, `ScheduledMessageRepository` (a live list after iOS's `scheduledMessagesViewForLocation`),
  `MessageSearchRepository`, `InlineBotRepository`, and the one-message requests in `MessagesRepository`. Paid
  reactions wait for part 5.
- **Part 4 (the chats' methods):** full infos in the store (`PeerRepository`); `PeerInfoRepository`,
  `ChatSettingsRepository` (the self-destruct timer too), `ChatMemberRepository` (with the online count),
  `InviteLinkRepository`, `ChatCreationRepository`, `ReportRepository`, `AddressNameRepository`,
  `ChatEventLogRepository`, `SponsoredMessageRepository`, and `privacy.BlockedPeersRepository`; the chat list, chat
  search and messages repositories grew. The developer then had every list iOS keeps as a context made live
  (`PagedList` views through `PagedListLoader` in `AccountStore`): members, invite links, join requests, the admin log,
  groups in common, the block list, recently found, top, similar and recommended chats, sponsored messages. A guard
  bot's join approval waits for Web Apps.
- **Part 5 (gifts and Stars, without buying Stars):** the `payments` repositories after iOS's files (Stars, gifts,
  collections, auctions, offers, payment forms), paid reactions, paid messages and subscription links; the balance,
  auctions and the default paid reaction follow TDLib's updates; received gifts, transactions, subscriptions, resale and
  crafting lists are live as iOS's contexts (`PageLoader` keeps TDLib's page objects). Not built: TON, buying Stars,
  revenue.
- **After part 5:** the three simplifications were made exact (`10-chat.md` §12): members matched by name as iOS with
  transliteration per platform (ICU4J on the desktop, web open: ICU4X or ICU in wasm being weighed), Stars transactions
  merged on top, the block list's count from the old values.
- **Web transliteration:** ICU4C 79.1 in wasm, `core/telegram/impl/icu` (`10-chat.md` §12).
- **Stage 11 (account and privacy):** `AccountDataRepository`, `PrivacyRepository`, `ActiveSessionsRepository`,
  `WebSessionsRepository` after iOS; the settings without TDLib updates are store views (`11-account.md`).
- **Stage 12 (links):** `ResolveRepository` and `WebPageRepository`, TDLib's requests (`12-links.md`).
- **Stage 13 (chat themes and backgrounds):** `ThemesRepository` after iOS's `Themes`, with the chat's theme and
  background moved in from `PeerInfoRepository` and the gift themes from `StarGiftRepository`; the share screen's
  theme went to `PeerInfoRepository`, as iOS keeps it in `Peers` (`13-themes.md`).
- **Stage 14 (stories):** `StoryRepository`, `StoryListRepository` and `StoryInteractionRepository` after iOS's
  stories in `Messages`; live stories wait for calls, statistics and business for their stages (`14-stories.md`).
- **Stage 15 (bots and Web Apps):** `BotStorageRepository` (a Mini App's DeviceStorage, SecureStorage and biometry
  in DataStore, the key in each platform's secret store, NNA on the desktop), `WebAppRepository`, `BotInfoRepository`,
  `AffiliateProgramRepository`, and additions to `InlineBotRepository` and `ChatSearchRepository` (`15-bots.md`).
- **Stage 16 (AI):** `AiComposeRepository` (styles, composing and fixing with AI, summaries kept by message) and the
  rich messages' translation; TDLib 1.8.71 has no `agent.*` or chat composing style (`16-ai.md`).
- **Seen twice (2026-12-06, 2026-12-07):** `:shared:jvmTest` aborted after its tests passed: `libtdjsonjava.dylib`
  freed a pointer it didn't allocate (`java-2026-12-06-214230.ips`), then a TDLib thread locked a mutex already destroyed
  at the JVM's exit and `std::mutex::lock` threw (`java-2026-12-07-005700.ips`); reruns passed. TDLib's JNI library at
  exit, not Kotogram's code. Once, too, `KoinGraphTest` opened an account after Koin had stopped
  (`ClosedScopeException` on the root scope); three reruns passed.
- **Stage 17 (calls):** TDLib's side only: `CallRepository`, `CallListRepository` (the history as live pages) and
  `GroupCallRepository` (group calls, video chats, live stories); the media engine (tgcalls, WebRTC on the web) is a
  module of its own later, after a research of its build (`17-calls.md`).
- **Stage 18 (notices and Premium):** `NoticesRepository` (suggestions, a frozen account, age verification, the app's
  configuration) and `PremiumRepository`; store billing waits for the shell (`18-notices-premium.md`).
- **Stage 19 (importing history):** `HistoryImportRepository`, TDLib's three requests; TDLib has no import progress
  (`19-history-import.md`).
- **Stage 20 (Telegram Passport):** `SecureIdRepository`, TDLib's requests; TDLib does the crypto with the password
  (`20-passport.md`).
- **Stage 21 (TON):** `WalletRepository`, `TonConnectRepository`, `OnRampRepository`, the gifts' on-chain offers;
  signing transactions is a module of its own later (`21-ton.md`). This closes the roadmap of `telegram-core.md`.
- **Files on the web** (2026-12-07, [research/web-files.md](research/web-files.md)), as tdweb does:
  - the worker keeps only `/tdlib`, the databases, in IndexedDB; TDLib's files directory is in memory
    (`/files/accounts/account-N`);
  - `WebFileRepository` moves a finished download into OPFS (`WebFileCache`, under its remote id) when it is first read
    and deletes it from TDLib (`deleteFile`); later reads come from OPFS, without TDLib;
  - TDLib doesn't see those files (storage statistics, `optimizeStorage`), as in tdweb;
  - the page asks the browser for persistent storage at start;
  - not run in a browser. Files already under `/tdlib/accounts/account-N/files` leave IndexedDB as they are read;
    clearing the site's data drops the rest.
- **Picked files** (2026-12-07, [research/web-files.md §8](research/web-files.md#8-uploads-2026-12-07)): a picked file is
  FileKit's `PlatformFile`; `FileRepository.inputFile` gives TDLib its path on the desktop, a generated copy on
  Android (a `content://` Uri) and iOS, as Telegram X does, and a WORKERFS mount in the worker on the web, as tdweb
  does. Not run on a device or in a browser.
- **Streaming** (2026-12-07, [research/web-files.md §9](research/web-files.md#9-streaming-2026-12-07)):
  `FileRepository.downloadFilePart` downloads and reads a part on every platform; on the web `streamUrl` gives a
  media element a URL under Kotogram's service worker, which asks the page for parts of 512 KB as Web A's does. A part
  far into a big video takes the worker's memory up to it. Not run in a browser.
- **Next:** the later stages of `telegram-core.md` (boosts and statistics, business, communities, folder links, direct
  messages topics, welcome messages), or the native modules left for later: the calls' media engine and TON signing.

**2026-12-06: `core:telegram`, stage 9 (notifications and push)**, committed (`1057441`)
([research/core-telegram/09-notifications.md](research/core-telegram/09-notifications.md)):
- **The developer's decisions** (§9):
  - `core:telegram`'s side first (settings, TDLib's notification API, registering tokens, processing a push), then
    Nucleus's notifications on the desktop;
  - TDLib's notification API, which is also what a push turns into;
  - FCM and drawing in the shell; no push on iOS and macOS while the Apple account is a free team's;
  - iOS's three parts, and iOS's "notifications from all accounts", on by default, in `app.preferences_pb`;
  - Nucleus's common DSL first; the message's text moved to `core:resources`, as iOS's `TelegramStringFormatting`.
- **New:** `NotificationRepository`, `PushNotificationRepository`, `InAppNotificationSettingsRepository`,
  `NotificationSettingsRepository`, `ApplicationBindings.notificationToken`; token registration in
  `SharedAccountContext`; `NotificationContents` (common) and `DesktopNotifications` (JVM) in the shell.
- **Not yet:** FCM and Android's drawing (needs a Firebase project and the FCM credentials on my.telegram.org), APNs,
  WNS, a click opening the chat, replies, grouping by chat. What each push service still needs, the developer's steps
  first: [09-notifications.md §10](research/core-telegram/09-notifications.md#10-what-push-still-needs-written-down-on-2026-12-06). A real notification hasn't been seen: Nucleus shows them
  only from a packaged `.app`, with a signed-in account.

**2026-12-06: Nucleus 3.0.3, the first stable 3.0**, committed (`472a16f`):
- **What changed:** `nucleus` 3.0.3 instead of `3.0.0-dev-202611222143`. Its 3.0 renamed `decorated-window-*` to
  `window-*` (`nucleus.window-runtime`, `nucleus.window-material3`; Kotlin packages unchanged). `composewebview` 1.0.3 is
  replaced by Nucleus's own `nucleus.webview` (the same packages, rewritten WKWebView, WebView2 and WebKitGTK backends):
  the old artifact pins `nucleus.decorated-window-tao:2.5.5`, which no longer merges with `window-runtime`. The desktop
  classpath now holds only 3.0.3's Nucleus; `kotlinx-coroutines-swing` still comes in through Calf's desktop UI.
- **The web proxy's carrier** kept its code: the 3.0.3 sources still bridge through `window.ipc.postMessage` with the
  same JSON and still ask about the first load twice as a redirect (`WebViewDesktop.kt:338-347`), so both workarounds
  stand. The carrier itself still runs on no relay.
- **Fixed on the way, older than the upgrade:** every start without an account crashed on the sign-in's scope, which has
  no account `ImageLoader` (`NoDefinitionFoundException` for `coil3.ImageLoader` in `unauthorizedAccount`; the old build
  crashed the same way). `RootNavigation` now provides the account's loader only when its scope has one.
- **Checked:** `spotlessCheck`, `detekt`, 387 JVM tests (the catalog's 71 among them); the catalog's 70 screenshots
  recorded again, 68 identical in RGB, the 2 of `network-image` that differ on every run restored. The catalog's
  `buttons` and `top-bar` pages in real windows, old build (a worktree of HEAD) against new: identical pixels outside the
  spinners, native glass buttons and switches included. The app's QR screen against December 4's screenshot: identical
  outside the QR card.

**2026-12-06: `core:telegram`, stage 8 (signing in)**, committed (`ee26658`)
([research/core-telegram/08-auth.md](research/core-telegram/08-auth.md)):
- **The developer's decisions:**
  - the sign-in and the signed-in account's `Auth`, as iOS's two;
  - iOS's error type per request; TDLib's request names;
  - also the account reset, the "code didn't arrive" report, the email reset, and recovery with a new password.
- **New:** `UnauthorizedAuthRepository` and `AuthRepository` in `core:telegram:api`'s `auth` package, with iOS's error
  types. `feature:auth` is `api` and `impl` only, so no feature has a `domain` or `data` any more.
- **A finding in tdlib-kmp** (§10): `PhoneNumberAuthenticationSettings.firebaseAuthenticationSettings` is non-null,
  though TDLib asks third-party apps for null. So the phone number still goes without settings and login tokens.
- **Not yet:** screens for the new requests and for two-step verification.

**2026-12-06: `core:telegram`, stage 7 (background work)**, committed (`6285b77`)
([research/core-telegram/07-background.md](research/core-telegram/07-background.md)):
- **The developer's decisions** (§11): parity between the platforms by Apple's and Google's rules. Media being sent and
  downloads get a system task from the moment they start: a continued processing task on iOS 26, a UIDT job on Android
  14+, WorkManager's foreground worker below 14. Messages get `beginBackgroundTask` on iOS and expedited work on
  Android. The person's cancel deletes the uploads and pauses the downloads. The notification permission isn't asked
  yet.
- **Also read:** the official Android client (§3). It keeps only video and stories being sent, with `dataSync`
  foreground services.
- **New:** `SharedWakeupManager` and `BackgroundWork` in `core:telegram:api`; `AccountTasks`, `pendingMediaUploads`
  and the network kick in `impl`; `shared/background` on Android and iOS.
- **Not yet:** a check on the Samsung (Android 16) and an iPhone with iOS 26; deleting uploads after a Task Manager
  stop.

**2026-12-06: `core:telegram`, stage 6 (files)**, committed (`31498d5`)
([research/core-telegram/06-files.md](research/core-telegram/06-files.md)):
- **The developer's decisions:** Coil in a module of its own (`core:media`), as iOS's `PhotoResources`; iOS's
  `MediaResourceStatus`; media sending with progress, TDLib's download manager, storage and progressive photos all in;
  Telegram X's priorities; a file's current state asked from TDLib when followed, as iOS, not kept.
- **New:** `FileRepository` (status with progress, from `getFile` and then `updateFile` as iOS's `MediaBox`; downloads
  as TDLib's synchronous `downloadFile`, cancelled when the last one waiting leaves; uploads; storage),
  `DownloadsRepository` over TDLib's download manager (`FileDownloads` follows it), `core:media` (fetcher, keyer, size by
  the view, thumbnails, the account's `ImageLoader` in Koin).
- **Not yet:** the photo's step through its smallest size (comes with the message bubble).
- **Next:** stage 7, background work: WorkManager for downloads and sending, iOS's background tasks.

**2026-12-06: `core:telegram`, stage 5 (messages)**, committed
([research/core-telegram/05-messages.md](research/core-telegram/05-messages.md)):
- **The developer's decisions:** iOS's history window around an anchor; TDLib's `sendMessage` as it is; text now,
  media with the files' stage; reading as iOS.
- **New:** `MessageHistoryRepository` (windows of chats, topics and threads, kept from the updates, chats opened while
  collected, arrivals read as iOS) and `MessagesRepository` (TDLib's commands, the count of messages being sent).
- **Next:** stage 6, files: downloads with and without progress, the image loader through Koin, photos.

**2026-12-05, night: `core:telegram`, stage 4 (the store and the chat list)**, committed
([research/core-telegram/04-chat-list.md](research/core-telegram/04-chat-list.md)):
- **The developer's decisions:** the store written anew; iOS's parts (`ChatListRepository`, `ChatFolderRepository`,
  `ForumRepository`, `PeerRepository`, `ChatSearchRepository`); one row type for chats and topics; every uncounted list
  loaded once after sign-in.
- **What moved:** `feature:chats:{domain,data}` are gone; `AccountStore` lives in `core:telegram:impl`.
- **New:** a forum's whole topic list, kept from pages and updates as iOS and Desktop do; folder and topic commands.
- **Next:** stage 5, messages (history and sending).

**2026-12-05: chat folders and badges in the navigation**, research only:
- **What is wrong now:** the first frame lacks folders, and folder badges arrive only once TDLib knows the whole folder.
- **What was read:** Telegram Desktop, Telegram for macOS and Telegram X, with a proposal:
  - a hot folder state per account;
  - a loader that makes TDLib count every folder;
  - one mapping;
  - numbers in the badge.
- **Waiting for:** the developer's choice of what the badges count
  ([research/folders-and-badges.md](research/folders-and-badges.md) §8).
- **The architecture question it raised:** the developer is open to one `core:telegram` module, a TelegramCore over
  TDLib, if it makes the work easier to maintain. The proposal covers its modules, the inside of an account, the rules,
  background work per platform and the migration in steps ([design/telegram-core.md](design/telegram-core.md)). It
  awaits approval.
- **Components:** the work on foundation's styles is committed as `050711d`. The catalog's `network-image` screenshot
  passes or fails depending on whether Coil's crossfade has finished when it is taken.

**2026-12-04, night: Compose Multiplatform 1.13.0**, uncommitted:
- **What changed:** CMP and material3 1.13.0, navigation3-ui 1.2.0, Haze 2.2.0 and Nucleus `3.0.0-dev-202611222143` from
  Maven.
- **Why it was possible:** Nucleus#671 closed on 2026-11-21. `placedAsOverlay` is upstream as #924, so `mavenLocal` for
  Nucleus is gone.
- **`compileSdk` 37.1** (`android-minorsdk`): Compose 1.13's Android AARs require it.
- **Verified:**
  - all 70 catalog screenshots are pixel-identical after re-recording;
  - spotless, detekt and the tests pass, and Android, iOS (metadata and `iosArm64`) and wasm build;
  - the desktop app opens its QR screen.
- **Styles on foundation's own API** (`CustomStyle`, `StyleProperty`, `StyleResolver`, `Modifier.styleable(resolver)`,
  values read in layout and draw), as the developer chose ("как в официальном апи"); the bridge is gone. Moved by
  2026-12-05: `Switch`, `ScrollIndicator`, `QrCode`, `NetworkImage`, `Avatar`, `IconButton`, `GlassIconButton`,
  `FastScroller`, `Checkbox` ([research](research/m3-style-api.md#the-other-own-components-2026-12-05)). M3's wrappers
  and the screens' styles stay on the old scheme until M3 ships its styles.
- **Slots:** the design system has its own `Text` and `Icon`, coloured in draw from the nearest styled ancestor (the
  developer's choice; M3's StyleLocals, 4348773, are in review). Slots take nested styles; 1.13.0 breaks them, so our
  shim resolves them until aosp/4443804 ships ([research](research/m3-style-api.md#nested-styles-are-broken-in-1130)).
  On it: `ListItem`, the fast scroller's `bubble {}`, the switch's `thumb {}` and `ChatListItem`
  ([research](research/m3-style-api.md#chatlistitem-2026-12-05)) and the fields
  ([research](research/m3-style-api.md#the-fields-2026-12-05)): every own component is on it. Material 3's wrappers,
  `OptionPicker` and the screens' styles keep the old scheme until Material 3 ships its styles.
- **Destructuring:** the build warns as Kotlin 2.5 does (`-Xname-based-destructuring=name-mismatch`); positional
  `(a, b)` with other names than the properties' is gone from the code, as ktlint 1.8.0 can't parse `[a, b]`.

**2026-12-04, evening: component APIs stabilised** ([design/components-api.md](design/components-api.md)), uncommitted:
- **`ChatListItem`** has M3's interactive shape: `onClick` and `selected` + `onClick` overloads, `onLongClick`, slots that
  provide their style.
- **`TopBar`** gained `subtitle` and renamed `navigation` to `navigationIcon`.
- **The ink** is public in `core.designsystem.effect` (`Modifier.invisibleInk`, `addSpoiler`, `spoilers()`).
- **Next, with the messages screen:** dust as a shared state with keys (`rememberDustState`, `dustHost`, `dustSource`,
  `dissolve(keys)`), and the ink's reveal state.

**2026-12-04, later: the chat list's mapping made plain, a folder choice fixed** (the developer: "Маппинги в ui модели
должны быть тупыми и прямыми / И без лишних выкрутасов"):
- **Pinned first:** `ChatListRowMappingTest` compares 39 TDLib-built entries with
  `feature/chats/impl/src/jvmTest/resources/chat-list-rows.txt`. Re-record it with `RECORD_CHAT_ROWS=1` only when a
  change in the rows is meant.
- **`toRow()` is one constructor call** with each field in place.
- **Deleted:** the single-use composable mappers (`AuthorNameExt`, `AvatarBadgeModelExt`, `RowTitleExt`, `StoriesModelExt`,
  `TitleMarkModelExt`, `TopicModelExt`, `TypingModelExt`) and `ChatFolderTabExt`. Their `when`s now sit where they are used,
  in `ChatRow` and `ChatsDestination`.
- **Previews:** `PreviewContext` is typed (`StringResource`, no `Any`). The service notifications' code is marked when the
  preview is built, instead of re-wrapping the preview afterwards. A message's caption comes first, then one label per
  content type. `TypingModel` lost its derived `action`.
- **Verified:** the rows are unchanged and the list's screenshots are identical to the pixel before and after.
- **Bug fixed:** choosing "All chats" in the sidebar, the rail or the iPad's sidebar while another folder was open did
  nothing. Its key equals the chats tab's (`ChatListRoute()` == `ChatListRoute(ChatListMain)`), and the shell took it
  for the tab. The suite now reports a tab and a child separately (`onSelect` → `selectTab`, `onSelectChild` →
  `navigate`), as M3's items each carry their own `onClick` [U: not clicked through on a device or the desktop].
- **Left for the developer**, non-standard but behaviour they rely on:
  - `AccountManager` closes an account's Koin scope after a fixed `SCOPE_CLOSE_DELAY`.
  - The search screen mirrors the suite's hosted field into its view model's `TextFieldState`.
  - One content key for every folder plus `LaunchedEffect(list)` keep the list screen across folders.
  - CLAUDE.md's `<Receiver>Ext.kt` rule is the opposite of Kotlin's conventions, which put a client's extensions next
    to that client.

**2026-12-04: `:prototype` is gone**, with its `TEMP KTG-9` hooks (the settings include, `shared`'s iOS dependency and
`Main.ios.kt`'s branch, `jvm-app`'s window, `android-app`'s debug `PrototypeActivity`, detekt's exclusion); its reference
material stays in the ignored `prototype/references/`. The desktop window now opens at the canvas's 1000 × 640 with
Nucleus's `macOSLargeCornerRadius()`, which the prototype's window had (the buttons at AppKit's unified positions).

**2026-12-04: the tabs' icons are Telegram's, static** ([design/navigation.md](design/navigation.md) §7):
`KotogramIcons.TabChats` and `TabSettings` from Telegram-iOS's `ic_tb_chats.pdf` and `ic_tb_settings.pdf`; animation
was looked into (it works in UIKit's bar through its private image views) and dropped by the developer as too fiddly.
Seen on the emulator and the iPhone simulator.

**2026-12-03, night: the navigation tidied, Android's bar blurred**, uncommitted ([design/navigation.md](design/navigation.md)
§2, §4, §7). One `NavigationSuiteDisplay` in `core:navigation:impl` replaces `shared`'s shell and the prototype's
copy; features contribute `NavigationSuiteDestination`s (the design system's contract, a composable `item()`) instead
of the removed `NavigationDestination`/`NavigationChild`/`NavigationBadge`; the chat list takes `onFolderSelect`
explicitly; Android's bar runs over the scene with the top bar's scroll edge effect mirrored (`ScrollEdgeEffect`,
now shared). Checked: spotless, detekt, the JVM tests, iOS metadata and `iosArm64`, wasm; the emulator's bar and the
iPhone simulator. 

**2026-12-03, evening: the navigation is implemented in the modules**, uncommitted
([design/navigation.md](design/navigation.md)). The developer agreed to the proposal ("Ну давай пробуем реализовать
нормально"): Navigation 3 in Compose is the truth, the platform's own chrome around it, one wrapper.
- **In the tree:** `core:navigation` (`TopLevelNavKey`, `NavigationDestination`, `ListDetailPanes`,
  `navigation(contentKey = …)`; `NavigationState` with a back stack a tab, `DefaultNavigator`, `ListDetailScene`, the
  phone bar's scene decorator); the design system's `NavigationSuiteScaffold`, `NavigationSuiteBar`,
  `currentNavigationSuiteType()`, `LocalNavigationSuite` and the iOS override `SystemTabBarOverride` (UIKit's
  `UITabBarController` as a child of Compose's host controller, not an interop view); `shared`'s account shell
  (`AccountNavigationSuite.kt`); `ChatListRoute(list)` with the folder, the chats and search destinations with badges
  and folders; a new `feature:settings:{api,impl}` with an empty settings screen as the second tab; `TopBar` keeping
  clear of a bar over it and of window buttons the column holds; the desktop's minimum window 576 × 480 and the web
  page's CSS minimum.
- **`:prototype`** now runs the same shell over its sample screens (its own navigation and `NativeTabBar` are gone):
  `KOTOGRAM_PROTOTYPE=taps|sidebar|plain` on iOS, `--ez demo true` on Android, `PROTOTYPE_FRAMES` renders on the JVM.
- **Checked:** `spotlessApply`, `detekt`, JVM tests (navigator 7, chats 9, `KoinGraphTest`, components 25, catalog
  71), compilation for the JVM, iOS simulator and `iosArm64` with iOS metadata, wasm, Android `assembleDebug`, and the
  looks in §6 of the design.
- **Next:** the developer looks at the screenshots; then the real app on each platform, the iPad in landscape with a
  folder chosen in the sidebar, the iOS back swipe, a real window on the desktop, and deleting `:prototype` with its
  `TEMP KTG-9` hooks.

**2026-12-02: the search's morph is removed and the navigation is being designed anew**, uncommitted. After 17 days
away the developer dropped the morph between the list and the search ("я понял что мы не можем это реализовать
нормально") and set the direction: a navigation bar on every platform, the platform's own search where it has one, a
design first, then a prototype, then the port.
- **Decided by the developer:** iOS and iPadOS get the system's tab view with its embedded search ("полоса поиска
  встроенная нативно в tab view"); the desktop gets variant B of the design canvas: the navigation as a sidebar with the
  search field on top and the folders in it, three columns, after macOS's Settings and Music; Android gets a navigation
  bar and a search button in the top bar that opens a screen. The search stays a node of the navigation graph on every
  platform, the desktop included. The navigation chrome is to be a Navigation 3 decorator. Tabs to start with: Chats
  and Settings.
- **The design canvas** (eight screens drawn by hand, never rendered by the agent):
  https://claude.ai/artifact/Dkps3Vy71u9cHiGeFh6Ny8
- **What the libraries give** (read on 2026-12-02): Navigation 3 1.2 has `SceneDecoratorStrategy`
  (`NavDisplay(sceneDecoratorStrategies = …)`), and Google's recipe `navscenedecorator` (android/nav3-recipes) puts a
  navigation bar or rail around scenes with it: `NavigationState` with a back stack a top-level route, a `Navigator`,
  and a decorating `Scene` that keeps the bar in place with `movableContentOf` and `sharedElement`. JetBrains'
  [Liquid Glass page](https://kotlinlang.org/docs/multiplatform/ios-liquid-glass.html) lists the ways to native bars:
  a SwiftUI shell or UIKit coordinators that own the navigation with a Compose controller a screen, or navigation kept
  in Compose with native bars as interop controls (what Calf does with a bare `UITabBar`), which is the one a scene
  decorator fits. UIKit's embedded search needs `UITabBarController` with `UISearchTab`
  (`automaticallyActivatesSearch`, iOS 26; in Kotlin/Native 2.4.20's bindings); whether that controller can lie over
  one Compose scene with empty tabs is unknown and is the prototype's first question.
- **Removed from the tree on 2026-12-02** (the tree before is `refs/snapshots/ktg-9-before-native-nav`):
  `ChatSearchTransition.kt`, `SearchBarPlaceholder`, `SearchField`'s `expansion` with the glass field's choreography
  (`GlassSearchView.setExpansion`), `LocalNavSharedTransitionScope` and `SharedTransitionLayout` in `RootNavigation`,
  `PreviewNavigationScopes`, `ChatsStand` with `ChatSearchTransitionTest` and `ChatSearchBackTest`, the catalog's
  SearchBar page and its screenshots, the sample chats the search fell back to (`TEMP KTG-9`), `searchPadding` and
  three test dependencies of `feature:chats:impl`. `SearchFieldStyle` is the committed one again.
- **What is there instead:** a search item among the chat list bar's actions on every platform, pushing
  `ChatSearchRoute` with the platform's transition; `SearchField(onCancel)` in the search's bar (Back on Material, the
  glass close button on iOS 26). [design/top-bar.md](design/top-bar.md) §2.2.
- **Checked on 2026-12-02** (the developer allowed builds: "Да давай и присылай скрины"): `spotlessApply` and `detekt`
  pass (detekt had one finding in the uncommitted list screen, a past-tense lambda parameter, renamed `onLoadMore`;
  spotless one in `CatalogTopBar.kt` from `a15a732`, two trailing commas); `:android-app:assembleDebug` and the iOS app
  (`xcodebuild`, Debug, simulator) build; `components` and `feature:chats:impl` compile for `iosArm64` too, `components`'
  iOS metadata and `shared` for wasm; JVM tests pass: `components` 25, `feature:chats:impl` 9, `shared`'s
  `KoinGraphTest` on real TDLib. **Not checked:** the real app wasn't started on any platform after the cleanup, so the
  search item in the bar and the plain push were seen only through the prototype's twin of them; the catalog's three
  `top-bar` screenshots are stale (the page's example shows a `SearchField` now), and so are the chat list's screenshot
  test images.
- **Found:** `prototype/references/` (3.9 GB) was untracked and not ignored; it is in `.gitignore` now.

**2026-12-02, late: the navigation prototype runs on every look** (`:prototype`, temporary; its hooks are marked
`TEMP KTG-9`: the include in `settings.gradle.kts`, `shared`'s iosMain dependency and `Main.ios.kt`, `android-app`'s
debug `PrototypeActivity` with its manifest and dependency, detekt's exclusion in the root build).
- **What it is:** `PrototypeNavigation` keeps the recipe's `NavigationState` and `Navigator` (a back stack a top-level
  route) and gives `NavDisplay` one `SceneDecoratorStrategy`, `NavigationSuiteSceneDecoratorStrategy`, after the
  recipe's: it wraps the scenes of top-level entries (entry metadata `topLevel()`, which also gives them a fade between
  each other), or every scene where the suite is persistent, in a scene that lays the platform's suite out: Material 3's
  `NavigationBar` under the content on Android, a sidebar beside it on the desktop (the search field on top, the
  folders, Settings at the bottom: variant B), and on iOS nothing drawn by Compose. One departure from the recipe: a
  scene that leaves for one without the suite keeps it (`targetHasSuite`, read from the back stack), so the bar goes
  with its screen instead of vanishing at the push's start. On the desktop the recipe's list-detail scene, with a
  placeholder, puts the list and the chat side by side. The search is `PrototypeRoute.Search` everywhere: a top-level
  route where the suite holds the field (iOS, desktop), a pushed screen with its own `SearchField` on Android; the
  query is one `TextFieldState`, emptied when the search is left.
- **iOS:** `PrototypeRootController` has two children: the Compose controller and, above it, `NativeTabBar`'s
  `UITabBarController` in a view that lets touches through (`hitTest` returns nil for the tabs' empty content views).
  Its tabs are `UITab`s with empty controllers and a `UISearchTab` (`automaticallyActivatesSearch`) whose controller
  holds a `UISearchController`. The `NavigationSuite` composable draws nothing and keeps UIKit in step: the selection
  and the query both ways, `setTabBarHidden` when its scene leaves. The bar's height reaches Compose as the Compose
  controller's `additionalSafeAreaInsets`, from `contentLayoutGuide`, so `WindowInsets.safeDrawing` carries it and no
  screen knows of the bar.
- **Seen on 2026-12-02** (screenshots sent to the developer; iPhone Air and iPad Pro 11" simulators on iOS 27.2, the
  `Resizable_Experimental` emulator, JVM renders): on the iPhone the system's glass tab bar lies over the Compose list
  with the search as its own button; selecting the search turns the bar into the system's field, the query filters
  Compose's results, a pushed chat hides the bar. The bar's own controls pressed through their actions
  (`sendActionsForControlEvents` on the view `hitTest` gives: the search button, the close button, a tab; typing through
  `insertText`) take Compose along, and the close button returns to the tab the search came from. `hitTest` at the
  centre and at the top of the screen gives nil, so those touches are Compose's. On the iPad the same code puts the bar
  at the top; the search field exists there only with the search tab's own navigation bar shown
  (`KOTOGRAM_PROTOTYPE_NAVBAR=shown`), at the trailing edge. On Android: the search item in the top bar, the search as
  a pushed screen with the keyboard, the navigation bar leaving with its screen. On the desktop: three columns, the
  search a node of its own that takes the list's column while the field in the sidebar keeps its focus.
- **Not seen:** the on-screen keyboard on iOS (it never showed in the headless simulator though the field was first
  responder), so where the field sits above it and what the results' bottom inset is then; a finger; a device; a back
  swipe; rotation; iOS 18 to 25 (the same `UITab` API without glass); the iPad's top inset with the search's navigation
  bar; macOS's native `NSSearchField` (the sidebar is all Compose, and nothing ran in a real window); right-to-left.
  The tab bar's icons are SF Symbols by name, not `KotogramIcons`.
- **Run it:** iOS `SIMCTL_CHILD_KOTOGRAM_PROTOTYPE=demo xcrun simctl launch <udid> com.xbot.kotogram` (`demo` navigates
  from Compose, `taps` presses the bar's controls; a dump of UIKit's state is written to the app's
  `tmp/prototype-dump-N.txt` before each step); Android `adb shell am start -n com.xbot.kotogram/.PrototypeActivity --ez
  demo true`; the desktop's renders `PROTOTYPE_FRAMES=<dir> ./gradlew :prototype:jvmTest`. Checked with it: the
  prototype compiles for the JVM, Android, the iOS simulator and `iosArm64` with its iOS metadata; its one JVM test
  passes.
- **Next:** the developer looks at the screenshots. Then what decides the port's shape: the keyboard and a real finger
  on a device or in the Simulator's window, a back swipe, and AppKit's search field in the desktop's sidebar. Then the
  port: `NavigationState` and the decorator into `core:navigation`, the suite as a design system component with its
  iOS and desktop looks as overrides, `MainViewController` returning the root controller, `topLevel()` and the panes in
  the features' entries, and the prototype with its hooks deleted.

**2026-12-03: the blur under the desktop's sidebar works**, uncommitted ([macos-sidebar.md](research/macos-sidebar.md)
§4). The developer wants the window to show a blur of the desktop under the sidebar ("я хочу чтоб окно просвечивало с
блюром фон рабочего стола"); had it failed, a navigation drawer as in Material's navigation suite, designed in HTML
first. `:appkit`'s `MacVisualEffect` (an `NSVisualEffectView`: behind-window, the sidebar material, always active)
lies under the prototype's column through Nucleus's `NativeView`, in place of `windowGlassRegion`. Over a striped
window the screen shows the stripes blurred under the column, the same pixels as a plain AppKit window. The night
before's flat colours came from window captures, which never show what is behind a window. macOS 27's own sidebar
is flat either way. Open: always active or following the window, the light appearance, Windows and Linux, the
canvas's `macOS-B`.
**Decided the same day:** no blur ("давай не прозрачный"), not Material's drawer ("не материал, а именно вид
macOS"), all Compose ("все будет на компоузе"): the macOS 27 column, opaque, the same on macOS, Windows and Linux.
The canvas (https://claude.ai/artifact/Dkps3Vy71u9cHiGeFh6Ny8) keeps one desktop artboard, `Desktop`; the others
were deleted. `MacVisualEffect` is gone and the prototype's column is opaque, drawn by Compose on every desktop.
Next: the prototype's column to the canvas's numbers ([top-bar.md](design/top-bar.md) §2.6), the list's bar no
longer inset by the window's buttons, `KotogramWindowScaffold` with `macOSLargeCornerRadius()`, then the port.

**2026-12-02, night: the desktop's sidebar is decided**, uncommitted (research:
[macos-sidebar.md](research/macos-sidebar.md); the design: [top-bar.md](design/top-bar.md) §2.6).
- **Decided by the developer:** the side navigation follows macOS 27 (a plain full-height column; macOS 26 floated
  it as an island), Compose draws all of it, the search field included, the window's buttons come into it through
  Nucleus's invisible toolbar ("Нуклеус тулбар мне нравится"), and under it the window's material should show.
- **In the tree:** the prototype's desktop hook (`jvm-app`'s `Main.kt` and `build.gradle.kts`, `TEMP KTG-9`):
  `KOTOGRAM_PROTOTYPE=window` opens the prototype in `KotogramWindowScaffold(Modifier.macOSLargeCornerRadius())`.
  On a Mac the prototype's sidebar is a column over `windowGlassRegion(Sidebar)` under the band, the prototype's
  root paints nothing where a sidebar stands at the start, and `:prototype` depends on Nucleus's
  `decorated-window-tao`. AppKit's `NSSearchField` was tried as an override of `SearchField` and deleted the same
  evening: Compose lost the focus within a frame of gaining it (the cause wasn't found), and the decision made it
  moot.
- **Seen in the window** (macOS 27.2.1): the buttons at AppKit's positions, AppKit's pane with its hairline under
  the column. Not seen since the native field went: Compose's field in the column (`:jvm-app:classes` compiles).
- **Open:** the pane's colour against AppKit's own window (§5.6 of the design); the list's bar keeping clear of
  buttons that are no longer over it; whether a field in the suite keeps its focus when the suite moves between
  scenes (the native one didn't; Compose's was only seen in renders); `KotogramWindowScaffold` without the
  modifier; presses in the band with the toolbar there; spotless and detekt not run after this evening.
- **Next:** the developer's word on the material, then as before: the keyboard and a finger on iOS, a back swipe,
  the port.

**2026-11-14, night: the search rebuilt on Compose's own pieces** (its morph was removed on 2026-12-02, above), uncommitted, at the developer's word that the code
had no structure and made its own entities where Compose had them ("лишние сущности где можно было переиспользовать
готовое от compose"). The tree before it is the commit `refs/snapshots/ktg-9-before-refactor` (no branch):
`git diff refs/snapshots/ktg-9-before-refactor` shows only this work.
- **The morph is Compose's `sharedBounds`** (two pairs: the bars, centred in their bounds with the list's rows
  following them, and the placeholder with the field; `ChatSearchElement`), which only animate when both
  halves are composed, so a chat pushed from either screen gets the platform's push without flags; the search's
  backdrop fades by its entry's metadata with Telegram's 0.2 s in and 0.3 s out. Gone: `SearchBar` and its three looks, `SearchBarTransition`,
  `SearchBarLink`, `SearchBarMotion`, `SearchBarPart`, the capsule and pill layouts, `rememberListMorphsIntoSearch`,
  `rememberSearchMorphsIntoList`, `TopBar`'s `headerModifier`, and on iOS `GlassSearchBarOverride`,
  `GlassSearchBarView`, `SearchKeyboardProxy` and `CALayerExt` with `prepareNavigation`'s frames. Design:
  [design/top-bar.md](design/top-bar.md) §2.2.
- **The search's field is the design system's `SearchField`** (the country picker's) with `onCancel` and
  `expansion: () -> Float`; `SearchBarPlaceholder` is a `Row` drawn with `SearchFieldStyle`'s geometry, padded by its
  caller. The field opens from the placeholder's look by `expansion`, which the search's screen takes from its entry's
  transition on Telegram's spring: Material crossfades the loupe into Back and slides the loupe and hint from the
  middle; on iOS 26 the UIKit glass rides the shared bounds (a shared element's content is placed at the animated
  bounds, which an earlier note here denied), narrows by the close button, which comes from +84 at a scale of 0.001,
  and goes at once when it starts to close, where the placeholder takes over and slides its hint from the field's
  place to the middle (2026-11-15: a glass kept through the close runs ahead of the placeholder, see the design's
  §2.2). The lifecycle hooks of the glass field are gone. `GlassSearchView` reaches
  its UIKit actions through a weak reference.
- **Smaller, in the same pass:** the search's `TextFieldState` is the ViewModel's (`SavedStateHandle.saveable`); the
  search has its own `ChatSearchScreenStyle`; `ChatListScreenContent` is split into `ChatListTopBar`, `ChatList` and
  `EmptyChatList` with narrow parameters and the samples are in `ChatListSamples.kt`; the connection indicator's
  style lives in the screen's style; rows and tabs remember their emoji content; `TopBar`'s edge effect fades through
  `AnimatedVisibility`; `LocalNavSharedTransitionScope` is static.
- **Tests:** `ChatSearchStepTest` (the old choreography) is replaced by `ChatSearchTransitionTest` (the title row
  leaves upwards when the search opens and stays put when a chat is pushed); `ChatSearchBackTest` is kept;
  `TopBarWindowBandTest` lost its `headerModifier` tag; the screenshot test and the previews get the navigation scopes
  from `PreviewNavigationScopes`.
- **The prototype is deleted** (the developer's word, back to test by hand): the `:prototype` module, its include, its
  hooks in `shared` (`Main.ios.kt`, the iosMain dependency), `android-app` (debug `PrototypeActivity`, three debug
  dependencies) and `jvm-app` (`Main.kt`), the two iOS stands and detekt's exclusion for them. `ChatsStand` is a
  fixture in `feature:chats:impl`'s `jvmTest` now, without its filming script. Kept: `prototype/references/` (3.9 GB,
  ignored by git: the developer's Telegram recording, its frames, the runs, the scripts, the Telegram-iOS clone).
- **Checked on 2026-11-15, four times slower, on release builds** (at the developer's word: the Android emulator with
  R8 and a `speed-profile` compile, the iOS simulator's Release build; the slowing and the recording hooks are gone
  again). Fixed on the way: the folders ran into the field (the bars are centred in their bounds now, the list's rows
  follow by `BarPlaceholderSize` and the results stay put, [design/top-bar.md](design/top-bar.md) §2.2); the caret and
  the keyboard stayed while the search closed (the focus clears as its transition turns to close); the UIKit field's
  first frame put the hint at the edge (CMP runs `update` before it frames the view, so the width comes from
  Compose). The developer's rule for this: no workarounds for the platform's own limits, close is enough, clean code
  first. Seen and left: the field's content changes a frame or two before its bounds start (Compose starts bounds
  animations late); the first open on the simulator stalls ~230 ms, later ones don't; the emulator renders slowly in
  general (scrolling the list: 69 ms a frame at the median), so it says nothing of smoothness. Still different from
  the developer's earlier build: the keyboard rises after the morph; there it rose at the press (their call). CMP 1.12's parallel rendering is on by default
  (`ComposeContainerConfiguration.parallelRendering`).
- **Not checked:** `spotlessCheck`, `detekt`, the catalog's `search-bar` screenshots (stale: the page shows the
  placeholder and `SearchField` now). The search still shows sample chats while it has none (`TEMP KTG-9` in
  `ChatSearchScreenContent`), to be removed before the commit.

**Where the session of 2026-11-14 (afternoon, second Mac) stopped:**
- **The top bar and the search are in the app, uncommitted** ([design/top-bar.md](design/top-bar.md), §4 for what is
  done and what is left). `core:designsystem:components` has `TopBar` with a `content` slot, actions as items, a
  folding element and the desktop band; `SearchBarPlaceholder` and `SearchBar` with three looks (Material's pill,
  Apple's capsule by Compose, UIKit's glass on iOS 26); `SearchBarTransition` and the modifiers that move a screen's
  parts with the field. `feature:chats` has `ChatListScreen` on `Scaffold`, `ChatSearchRoute` with its screen,
  `ChatSearchViewModel` and `ChatSearchRepository` (recently found chats; a query through `searchChats` and
  `searchChatsOnServer`). `RootNavigation` wraps `NavDisplay` in `SharedTransitionLayout`. `SearchScaffold` is deleted.
- **Changed on the way**, with the reasons in the design's §2.2: the field is no shared element any more (it lagged a
  frame behind its screen's transition; it now travels from the placeholder's frame on that transition, as the UIKit
  bar always did), and no flag says which transition is the search's (each entry reads it from the back stack).
- **Fixed in the evening, after the developer saw neither glass nor Telegram's keyboard** (§2.2, §3):
  - The UIKit field had no glass, in the prototype and in the port: its views were sized through `layer.frame`, which
    leaves a `UIVisualEffectView`'s own parts at zero size. They are sized with `setFrame` now, and the field is a
    glass capsule with its rim (`port-g1`, read by pixels). The earlier claims of real glass had been made from
    positions alone.
  - The keyboard came a quarter of a second after the bar. It rises at the press now (`SearchKeyboardProxy`: a field
    focused before the navigation, which the bar adopts), as Telegram's, and so leads the bar, by 3 to 7 frames on the
    way in and 7 to 8 on the way back in a debug build on the simulator; Telegram's lead is none. A press its entry
    would drop (the screen not resumed) leaves the keyboard alone.
  - `GlassSearchBarView` was never freed: its actions held it, and so did the callbacks its composable gave it. Both
    cycles are cut and every bar is freed after its screen (measured with cleaners; the probes are removed).
    `GlassSearchView`, the country picker's field, hands its actions to UIKit the same way and wasn't looked at.
- **Checked on 2026-11-14:** `spotlessCheck` and `detekt` pass (the prototype is left out of detekt). The Android app,
  the desktop app, the web target and the iOS framework compile (`:android-app:compileDebugKotlin`,
  `:jvm-app:compileKotlin`, `:shared:compileKotlinWasmJs`, `compileKotlinIosSimulatorArm64`, `compileKotlinIosArm64`,
  the common and iOS metadata of `components` and `feature:chats:impl`). JVM tests pass: `components` (25, with the new
  `TopBarWindowBandTest`), `feature:chats:impl` (10, with `ChatSearchStepTest` and `ChatSearchBackTest`),
  `feature:chats:data` (8), `shared`'s `KoinGraphTest` on real TDLib, `:prototype` (4). The catalog's screenshots
  verify but `network-image`, as on every run here; the TopBar page's three were recorded again for a new example and
  the SearchBar page's three are new.
- **Seen running**, both with `ChatsStand` (the real screens with sample chats, no account): on the iPhone Air
  simulator (debug) the search opens and closes as the prototype's did, filmed and put beside the Telegram recording
  (`prototype/references/compare/telegram-vs-port-k4.mp4` is the last); typing and the close button were run by a
  script inside the app, never by hand;
  on the Android emulator (debug) Material's pill, title row and folders move together, a chat opens from the search
  and back returns to it.
- **Not checked:** the real app with an account on any platform, so the search's results from TDLib have never been
  seen; a release build and a device (in a debug build the entry's composition costs the transition its first 30 ms on
  the way in and 80 ms on the way back, where Nav3 composes the list anew); the desktop window (the band is held by a
  test with a band of its own making); a back gesture on iOS; right-to-left; the web beyond compiling.
- **Next:** the developer looks at the transition on the real list. Then, for the keyboard and the way back (§5,
  questions 5 and 6): measure a release build first; the search as Nav3's `OverlayScene` over a list that stays
  composed takes the 80 ms out of the way back; only a UIKit field that is already there at the press puts the
  keyboard and the bar in one frame. Then what §4 lists as left.

**Where the session of 2026-11-13 (evening, second Mac) stopped:**
- The day's six commits are reviewed in [review-ktg-9.md](review-ktg-9.md); none of its findings is fixed.
- The replacement for `SearchScaffold` is [design/top-bar.md](design/top-bar.md), with the developer's decisions of
  that evening: M3's `Scaffold` as glue, `TopBar` with a `content` slot (no `search`, no `accessory`), the blur as the
  bar's background, nested scroll, and the search as a route of its own with the field as a shared element; after
  midnight: on iOS the plain placeholder turns into Liquid Glass with a separate glass close button that moves with the
  field, on Material the field is one pill as the country picker's. Six questions are open there (§5).
- `:prototype` builds it (§3). It ran on the iPhone Air simulator (debug) and in JVM tests; its Android and desktop
  hooks compile and haven't been started. `./gradlew :prototype:jvmTest` passes.
- The search transition's reference is a screen recording of Telegram on an iPhone Air (2026-11-14, the developer's;
  `tg-real/real.mp4` in that session's scratchpad, not in the repository) beside Telegram's sources. On iOS 26 the bar
  is UIKit and animates itself with Core Animation (`TelegramSearchBar` in the prototype's iosMain), started on the
  frame Compose starts its transition; Compose moves the title row, the folders, the list and the search's
  background. On Material the field is one pill. What was tried and dropped is in §2.2. Not in the app yet; next is
  §4, from step 1.
- Temporary, marked `TEMP KTG-9`: the `:prototype` module and its include in `settings.gradle.kts`, its hooks in
  `shared` (`Main.ios.kt`, iosMain dependency), `android-app` (debug `PrototypeActivity`) and `jvm-app` (`Main.kt`),
  and the two stands `shared/src/iosMain/kotlin/SearchStand.kt` and `TelegramSearchStand.kt`. All of it is uncommitted.

**Where the session of 2026-11-13 (afternoon, first Mac) stopped:**
- **Online and the network** are committed: `online` follows the app's foreground on every platform (a minimized
  or hidden window included), the network type goes to TDLib from each platform's monitor
  ([research/online-status.md](research/online-status.md)).
- **The connection state** is committed: `feature:connection`'s `ConnectionStateRepository` (per account, iOS's
  0.3 s delay after ready), `ConnectionState.title`, and the chat list's state holds it.
- **The chat list's bar is WIP**, committed as such: `SearchScaffold` (title with the state's indicator, glass
  buttons, a prominent new message, a flat search folding on the iPhone, the folders, a progressive blur, Android's
  FAB), `ProminentButton` renamed `GlassButton` (prominent with a coloured container, plain glass with a clear one),
  and on the desktop an edge-to-edge window whose title band the bar draws itself. The prototype is
  [design/connection-status-prototype.html](design/connection-status-prototype.html); the macOS measurements, the
  title band's press problem and the Nucleus fork's uncommitted fix are in
  [research/macos-title-bar.md](research/macos-title-bar.md). The developer goes on with it at home.

**Where the last session stopped (2026-11-13, 02:00, on the first Mac), for the next agent:**
- **Everything is committed and pushed** (`feature/KTG-9-chat-list`, three commits over `7d03925`): the spoiler dust reworked (next point) with its three `chat-list-item` screenshots, [research/spoiler-dust-rendering.md](research/spoiler-dust-rendering.md) and the design doc; `tdlib-kmp` alpha03 from Maven Central; this file and [research/online-status.md](research/online-status.md). The working tree is clean.
- **The dust was reworked at the developer's request** (review the branch; if it isn't good, rethink the architecture; find the fastest drawing for every target; keep the common API a modifier). The first native take is deleted (`NativeDust`, `DustWindow`, `DustLayer`, `DustRenderer`, the GLSL in common code, `ViewExt`, `LayoutCoordinatesExt`, `RectExt`): it lay outside the scene, took a GL surface a spoiler and was never seen on a phone. The dust now stays in the scene on every platform, goes to the canvas in one `drawVertices`, and on Android a frame of it draws only its own rect ([design/designsystem.md](design/designsystem.md#components); the numbers and what was turned down are in the research note). `Modifier.invisibleInk(color) { areas }` is unchanged for its caller.
- **Checked the same night:** `spotlessCheck` and `detekt`; `components` compiles for the JVM, Android, wasm, the iOS simulator, `iosArm64` and its common, `skikoMain` and iOS metadata; `android-app` compiles (debug) and its release APK builds; `components`' 24, `feature:chats:impl`'s 6 and `shared`'s JVM tests pass (the last on real TDLib from the local alpha03); the catalog's screenshots verify but `network-image` (both themes), which fails on every run on this Mac and wasn't touched. On the emulator `Resizable_Experimental` (Android 17, release build, a stand activity that isn't kept): the frame's damage is the spoiler's rect, 3.9 % of the window where it was all of it; one spoiler takes 17.7 % of a core against 88.5 before and 12.4 for the `SurfaceControl` take, two take 22.6 to 32.1 against 89.9 and 36; the dust follows a scroll, lies under what is drawn over it, fades with its row and stops in the background. On the iPhone 18 Pro simulator (debug, a stand in `Main.ios.kt` that isn't kept) the dust draws and moves, and one spoiler takes 13.7 to 20.7 % of a core with the new drawing against 16.6 to 27.0 with points, where a screen without one takes 0.2; a `CAEmitterLayer` over an idle scene took 0.4 % of the app and about half of the scene's dust on the simulator's render side.
- **The app's minimum is Android 10 (API 29) since the same night**, the developer's call: `android-minsdk` in `gradle/libs.versions.toml`. Android 7 to 9 (5.5 % of devices) would have kept the slow drawing, and nothing below Android 10 had ever run this app. Gone with it: the points' drawing of the dust and its switch, the photo picker's `BitmapFactory` branch, and the API checks in `TextLayoutResultExt.android.kt` and `PlatformInfo.android.kt`.
- **Not checked:** a real phone (the SM-G990E wasn't connected), Android 10 to 16, 120 Hz, an iPhone (this working tree's release build is on the iPhone Air since 2026-11-13, 01:35, launched but not measured); the dust running in the desktop app and on the web (compiled, and drawn by the JVM tests and the catalog's screenshots only).
- **Found on the phone (2026-11-13), not fixed, the next task: after a while in the background the chat list stays stale for minutes.** Kotogram never sets TDLib's `online` option and never calls `setNetworkType`, so once Android 16 has cut a background app's sockets TDLib waits out a reconnect delay of up to 300 s; the process and its coroutines are alive. The developer asked for an observer that reports the online status: it was researched, not built. What was measured and read, what Telegram X does, where the signal comes from on each platform (the desktop's lifecycle never leaves `RESUMED` under Nucleus) and a design to start from are in [research/online-status.md](research/online-status.md).
- **Open for the developer:** the release build type signs with the debug key since `34c7fd7` (`android-app/build.gradle.kts`; the keystore branch is gone): right for measuring on the phone, not for `main`. iOS: an emitter or the scene's dust, after a measurement on the iPhone (the research note says what to measure). On Skia the scene's path has nothing left to cut but the number of frames (the note's profile of an iOS frame): a step of 32 ms for the dust there, as Telegram for Android has for its text spoilers, is the developer's to decide, since "no cap" stands.
- **`tdlib-kmp`:** alpha03 is merged and tagged (2026-11-13). `bugfix/td-receiver` held, over `a88496b`: `455b69e` (the flows of update classes in `UpdateFlows`, with explicit backing fields and `AtomicReference.updateAndFetch`; the developer allowed experimental APIs there, `kotlin.concurrent.atomics` is still one in Kotlin 2.4.20), `a5f4191` (`TdEvent` reads an event's `@extra` and `@client_id`, a request is registered once it is sent, the loop runs in `GlobalScope`; one `FakeTdLib` for the client's tests), `4514f5c` (README), `3721840` (`NativeTdLib` waits on `Dispatchers.IO`: its Mutex was already the guard) and `14491b4`: the receive loop runs while a client or a request expects an event. It used to stop with the last client, and TDLib still answers a request to a closed client (500, "Request aborted"), so such a request waited forever, in alpha02 too. Pull request #9 passed linux, apple with the iOS simulator, web and the Android emulator, and is merged as `310cdbb`; the tag `v1.8.69-1.0.0-alpha03` built every target and uploaded deployment `dfcffb1d-9e36-4a41-a004-de9ba54d5daf` to the Central Portal as `USER_MANAGED`. The developer pressed Publish at central.sonatype.com and **Maven Central serves alpha03 since 01:04** (all 33 artifacts, checked at 01:47); the GitHub prerelease exists. `settings.gradle.kts` no longer reads `io.github.xephosbot` from `mavenLocal()`: all 182 files of the release are on Maven Central, the client's JVM jar there is byte for byte the local build, and Gradle resolved the JVM and Android variants from it (the iOS and wasm ones weren't built after the change). `mavenLocal()` on this Mac was rebuilt from the same commit (00:19) and Kotogram's `shared` (1), `core:account` (31) and `feature:chats:impl` (6) JVM tests pass against it. This Mac's own alpha03 of 2026-11-07 is gone: its `@Serializable` envelope cost 69 % more an update than the branch's reading off the event's end (3726 against 2204 ns on the JVM) and 124 µs in the receive loop for a 70 KB answer against 43 ns, and the developer took the branch's way; the old work is a `git stash` there.
- **Decided with the developer** (earlier the same day, still standing): removing the backgrounds that overdraw the list (the window's, the two root `Surface`s in `RootNavigation`, the `Scaffold`'s) is a crutch, not done: a solid fill shouldn't cost much. No frame-rate cap on the dust (Telegram for Android holds its spoilers at 60). A Skia shader in Compose was turned down. **Changed by the rework:** "spoiler dust is drawn natively" meant GL on a `SurfaceControl` for Android; that is gone. `CAEmitterLayer` for iOS and macOS, as Telegram's `InvisibleInkDustNode`, is still open and not started; the web, Windows and Linux keep the scene's dust.
- **Devices:** the developer's phone `RZCW40ERVXY` (SM-G990E, Android 16, 120 Hz) may be used for tests; it locks with a PIN when it sleeps, so ask for it to be unlocked; never open a chat on it (that marks messages read on the developer's account). `svc power stayon usb` is still set on it (the phone was unplugged before it could be turned off): turn it off with `adb -s RZCW40ERVXY shell svc power stayon false` when it is connected, or with Developer options → Stay awake. The emulator `Legacy_API29` has a LeakCanary debug build and the developer's account.

**KTG-9 is on `feature/KTG-9-chat-list`, committed and pushed (the review's fixes, the performance pass and native dust in the commit after `20ebd82`): `ChatListItem` in the design system** ([design/designsystem.md](design/designsystem.md#components)), a chat list row after Telegram for iOS, brought to its pixels with `ChatListItemReferenceTest` against rows of the developer's iPhone screenshots. Those references are personal and only on the first Mac (`catalog-app/references/`, ignored by git); the test skips without them. The catalog has a page for the row. Letter avatars follow `AvatarNode` (SF Pro Rounded on Apple, centred by the glyphs' ink, iOS's tracking). The row's 14 icons are iOS's, written with the icons' DSL (strokes rebuilt from the PDFs' outlines) and shown on the catalog's Icons page; Telegram for Android's vectors were compared and match the screenshots less. Typography is two scales of constants, mobile (iOS sizes) and desktop (macOS sizes), switched by the theme and `ProvideFormFactor`; every role carries SF Pro's tracking, which also fits Inter to SF's widths on Android ([Typography](design/designsystem.md#typography)); components take roles and no longer set sizes or tracking (the per-component Apple tracking is gone). `ChatListItem` lays out both looks one way, by text baselines, and its style is colours, roles and the sizes and paddings that differ between the looks; its fixed geometry is private constants; letter avatars look as on iOS on every form factor; status marks scale with their box (20 on a laptop). Chat dates come from `relativeDateString` (Telegram for iOS's rule, native formatters on each platform: [Dates](design/localization.md#dates)) (the rule: [Adaptive styles](design/designsystem.md#adaptive-styles)). Other components' styles still hold constants of that kind: not cleaned up yet. Found on the way: Compose Multiplatform 1.12 never passes `StrokeJoin.Round` on to Skia ([Icons](design/designsystem.md#icons)); the row's icons and checks work around it, the older icons' polyline corners are still sharp on the desktop, iOS and the web. `feature:chats` draws its list with it: `ChatRow` fills the slots from `ChatListRow`, `ChatListScreenStyle` keeps only the folder tabs and the preview's emoji size, and the mapper adds what TDLib already gives: sending and failed from `sendingState`, the forwarded arrow (`forwardInfo` and no `importInfo`), the reaction badge (`unreadReactionCount`), the full-width separator after the last pinned chat and the list's last, and iOS's letters (one for a group or a channel; first and last word of a private chat's title; whole graphemes, so an emoji or a flag isn't cut). A first name with a space and no last name gives two letters where iOS gives one. Checked on 2026-11-11: `components` and `feature:chats:impl` compile for the JVM, Android, the iOS simulator, iOS metadata and wasm; `feature:chats:impl`'s JVM tests, `spotlessCheck` and `detekt` pass; the catalog's screenshots of the new page are recorded (touch and laptop) and verify. Recording on this Mac also changed `search-field` and `top-bar` (mobile), which this work doesn't touch: those were put back. Not run: the apps on a device or simulator with a real chat list.

**2026-11-12: every state of iOS's row.** The developer saw file names, story rings and forum topics on Telegram for Android that we didn't show, and asked for all of iOS's states, drawn from iOS's code. `ChatListItem` gained them ([design/designsystem.md](design/designsystem.md#components)): story rings, online, video chat, auto-delete and subscription badges, special avatars (Saved Messages, Replies, archive, deleted account), title marks (secret lock, bot verification, premium, verified, SCAM/FAKE, the direct-messages label), forum topics with the unread topic's highlight, folder tags, typing with iOS's six animated indicators, spoilers, more message icons, poll-vote badges, the archive row and a bot's Open button; ported from Telegram-iOS's sources and compared with that code run in Swift (the rings, dots and typing match within 1 %). `feature:chats` maps them from TDLib: `ChatStore` now also keeps supergroups, secret chats, chat actions, active stories (`loadActiveStories` for both lists), each scope's notification settings, forum topics (`getForumTopics` for forum rows, then `updateForumTopic*`), account options (`my_id`, the replies, service and verification-codes chats), and patches the last message on `updateMessageContent`, `updateMessageSendSucceeded` and `updateMessageSendFailed`. Muting now follows the scope's default (`useDefaultMuteFor`), which is why the developer's muted channel showed a blue counter. Previews cover all 109 `MessageContent` types after iOS's `ChatListItemStrings` with macOS's language pack: a document shows its file name, music "title — performer", calls their kind and duration, polls and checklists their title, service messages their own text; login codes from Telegram are hidden as a spoiler, Saved Messages show a forward's author. The archive row sits on top of the main list and opens the archive's list in place (no way back but the folder tabs yet). Animations follow iOS in code (status marks, counters, online, the pressed row, typing, spoiler dust, emoji loops, list moves). Not done: a pinned message's text ("pinned …" for now), the count of an album's photos (TDLib's last message is one of them), link-preview thumbnails, swipe actions, iOS's "reacted ❤ to your message" text. Checked on 2026-11-12: the changed modules compile for the JVM, Android, the iOS simulator, metadata and wasm; `feature:chats` JVM tests, `spotlessApply`, `detekt` and the catalog's screenshots pass (`network-image` flaky as before); not run on a device.

**2026-11-12, later: spoilers, blur, the topic's highlight and the press.** Committed in `20ebd82`. A spoiler entity from TDLib is now hidden (`toPreviewString` marked only custom emoji). Dust is iOS's emitter as a stateless `Modifier.invisibleInk`, over text only: thumbnails with a spoiler are blurred, as on iOS. No `Modifier.blur` is left in the row (it needs Android 12, the app starts at 7): a Coil `BlurTransformation` in common code blurs minithumbnails, spoiler thumbnails and the auto-delete badge's backdrop. The unread topic's highlight is one outline from `Path.addRectStack` on `androidx.graphics.shapes` (new direct dependency, 1.1.0, already there through Material 3). The row's press is the theme's indication; `pressedContainerColor` is gone. Details and what iOS's row has that ours doesn't: [design/designsystem.md](design/designsystem.md#components). Checked on 2026-11-12: `components`, `feature:chats:impl` and `catalog-app` compile for the JVM only; `spotlessApply` and `detekt` pass; `PathExtTest` (3) and `PreviewStringTest` (2) pass; the catalog's three `chat-list-item` screenshots were recorded again and verify (the dust is the same at a given time, so they stay stable), and the highlight and the dust were looked at in them. Not compiled: Android, iOS and wasm (the four `CoilBitmap` actuals were only analysed in Android Studio). Not seen: the dust moving, the blur of a real minithumbnail, a spoiler thumbnail and the auto-delete badge's backdrop (the catalog's samples are plain colours), anything on a device.

**2026-11-12, third pass: the forum row to iOS's pixel, and the dust's motion.** Committed in `20ebd82`. The developer sent a screenshot of iOS's forum row and found the dust less smooth than iOS's. The row is now `dark/8-forum` in `ChatListItemReferenceTest` (cut into `catalog-app/references/chat-list-item/dark/` on this Mac; the test now skips a row whose reference is missing instead of failing, so each Mac runs the rows it has): the highlight's edges, the topics and the arrow land on iOS's pixels ([design/designsystem.md](design/designsystem.md#components) has the numbers). The dust's speed and alpha come from the real `CAEmitterLayer`, run off screen with `CARenderer` and followed speckle by speckle (a Swift script, not kept): speckles were a third too fast and their alpha stepped in fifths. ExtendedSpans was looked at for the highlight and doesn't fit (Android only, a box a line). Checked: `components`, `feature:chats:impl` and `catalog-app` compile for the JVM; `spotlessApply`, `detekt`, `PathExtTest`, `InvisibleInkTest`, `PreviewStringTest` and `feature:chats:impl`'s JVM tests pass; the catalog's `chat-list-item` and `icons` screenshots were recorded again. Not compiled: Android, iOS, wasm. Not seen: the dust moving (only its numbers were compared), anything on a device.

**2026-11-12, fourth pass: the review's fixes.** Committed after `20ebd82`, with the performance pass and native dust. The developer asked for a review of the row and its blur (are Compose's and Kotlin's APIs used rightly) and then for all of it ([design/designsystem.md](design/designsystem.md#components) has the details). The title's text is a `Modifier.Node` measured with `TextMeasurer` that hands the row the line's end as an alignment line, where `onTextLayout` filled a `FloatArray`; Android's layout already counts the ellipsis in a line's right, so the Skia workaround added it twice there (read in `StaticLayout`'s `Ellipsizer` and `Layout.ellipsize`, then seen on an API 29 emulator: a cut line's right 596 against its ink's 592.5, the ellipsis 34 wide), and it is now per platform (`LineRightCountsEllipsis`). Custom emoji under a spoiler are hidden and the spoiler is left out of the semantics. Glyph bounds take outlines on Android (23 µs against 206 µs for the read back on an API 29 emulator, through a device test that was not kept; text that may hold an emoji keeps the read back, `‼️` and keycaps too, which U+FE0F makes emoji and `Chat.letters()` takes whole) and keep the read back on Skia (0.1 ms on the JVM; an outline take there cost 9.7 ms and sat 1.5 px inside the drawn glyphs, so it was dropped), cached by the layout's input. A status, count or badge on its way out keeps its last value through its `Transition`, not a state written in composition. `invisibleInk` lies between two layers of its own, runs its frame loop only while there is dust and draws its points through the platform canvas (Compose's `drawRawPoints` draws one point a call on Android and Skia). The topic highlight's shape is a state that `drawWithCache` reads. The row's models are data classes; the pinned colour is read while drawing; `TopicChip` stays inside its constraints; `ImageBlur` decodes small and caps its grid; the two unexplained `run {}` and the formatter-broken conditions are gone; `ProvidePlatformComponents` gives one fallback image loader (Coil's `SingletonImageLoader` is in the `coil` artifact, which the project doesn't take). `components` got a `skikoMain` source set for what the JVM, iOS and the web share. Checked on 2026-11-12: `spotlessApply` and `detekt`; `components` compiles for the JVM, Android, wasm, the iOS simulator and its `skikoMain`, common and iOS metadata, `feature:chats:impl` for the JVM and Android, `catalog-app` with its tests; `components`' 23 and `feature:chats:impl`'s 4 JVM tests pass; the catalog's screenshots verify but `network-image`, whose golden predated the blurred minithumbnail of `20ebd82`: recorded again (its crossfade stays flaky); `ChatListItemReferenceTest` gives `dark/8-forum` 2.93 % of the ink, as before. The emoji check was widened after that (U+FE0F and keycaps; found on a second look, not on a device) and checked by `spotlessApply`, `detekt` and `components`' Android compilation. Not run: the apps, anything on a real device.

**KTG-8** (`feature/KTG-8-native-app-language`): Android and iOS declare the app's languages, and a language chosen for the app in the system's settings is followed ([design/localization.md](design/localization.md)). The start is as before on every platform: bundled English or the stored language, then "Continue in …"; a tap downloads the pack. The `macos` pack's 25 languages are declared (`locales_config.xml`, a `.lproj` each).

Reviewed on 2026-11-11, in the working tree, not committed: AppCompat is gone (`MainActivity` is a `ComponentActivity` again, the platform's themes, no `AppLocalesMetadataHolderService`): below Android 13 there is no system setting, and `ChosenLanguageStore` keeps the choice, as Telegram X keeps it in its own settings. Android follows and tells only `LocaleManager`, on 13 and later, and matches with `LocaleConfig` and `LocaleList.matchesLanguageAndScript`; the hand-written matching and `SupportedLanguageTags` are gone. iOS reads `NSBundle.preferredLocalizations` and follows only a change since the last sync: before, a language chosen in Settings undid a switch made in the app at every start. `PlatformLanguage.set` is `sync`, called after a followed switch too. Checked after the review, the same evening: `feature:language:data`'s 21 JVM tests, its compilation for Android, `iosArm64`, `iosSimulatorArm64`, wasm and `compileIosMainKotlinMetadata`, `spotlessCheck`, `detekt`, `android-app:assembleDebug` and the iOS app with `xcodebuild` (Debug, simulator). On the Android 37 emulator (`cmd locale set-app-locales`): `de-AT` from the system switched the running app to `de` and the system kept `de-AT`; "Continue in English" switched back and set the system to `en`; a restart stayed English; `zh-TW` gave `zh-hant`; `ru` set while the app was stopped was followed at the next start; an empty list ("System default") changed nothing. On the iPhone 17 simulator (`-AppleLanguages`, a switch in the app through a temporary `KOTOGRAM_APPLY_LANGUAGE` hook in `Main.ios.kt`, removed): the first start only recorded `en`; `de` was followed; a switch in the app to `ru` survived a restart with `de` still set, which the first take undid; `fr` was followed. Not checked: Android below 13 (no such emulator on this Mac), the language row in iOS's Settings itself, a real phone.

Before the review, the same day: on an Android 37 emulator with a Russian system, English at once with "Продолжить на русском" under Next, and a tap downloaded the pack (2.1 s), switched the running app and set the app's language in the system to `ru`; a language set with `cmd locale set-app-locales` switched the running app and survived a restart, and the app started on an Android 11 emulator. The iOS app built with `xcodebuild` (scheme `ios-app`) with the 25 `.lproj` folders, and never ran with them. Not run on a real phone. The country's name on the phone screen lags behind a change of language: TDLib's list of countries is still the old language's. The desktop and the web have no `PlatformLanguage`: no system gives an app its own language there (macOS's per-app setting isn't read), and their system language already goes to TDLib as `system_language_code`, which is what the server's suggestion answers.

**KTG-7 is in `main`.** It came through one pull request from `refactoring/KTG-7-multiaccount-koin` on 2026-11-11, which carried KTG-1 to KTG-6 as well: `main` held only the initial commit before. That branch and `feature/KTG-1-login` are deleted, here and on GitHub; new work starts from `main`. In KTG-7 the developer brought a new multi-account design and asked to delete everything except the UI and rebuild on it. KTG-6 and everything before it end at `ba53a20`.

Checked on 2026-11-07: all 85 JVM tests pass (`KoinGraphTest` on real TDLib included), detekt is clean, and `shared` compiles for Android, the iOS simulator and the web (`compileAndroidMain compileKotlinIosSimulatorArm64 compileKotlinWasmJs`). `jvm-app` ran on the desktop: the login screen offered "Продолжить на русском" for a `ru-RU` system, and a stored `ru` started the next run in Russian. `AndroidDatabaseKeys` has never run.

Checked on 2026-11-08: `core:designsystem` builds for Android, the JVM, the iOS simulator and the iPhone; the catalog's 56 screenshot tests match; the catalog ran on the desktop with AppKit's glass icon button, checkbox and switch. The country picker ran on an Android phone (debug) before its drag handle went; the APK after that is built, not installed. A release build is installed on an iPhone Air and hasn't been looked at.

Checked on 2026-11-10, on a second Mac and committed as `afb3131` ("wip fixes", with the new ktlint settings and Compose rules for detekt, partly applied; the rest on 2026-11-10 on the first Mac): native overlays on macOS stay through screen transitions and are cut with their screen, on recordings of the catalog's Transitions page (`-Dcatalog.page=transitions -Dcatalog.autoplay=true`). Besides that: `:core:designsystem:jvmTest` passes; `shared`, `jvm-app` and `feature:auth:impl` compile for the JVM and `core:designsystem` for the web; Android and iOS weren't compiled, and nothing but the catalog ran. `detekt` fails on 12 findings, none in a file this change touched (`MediaQuery*`, `MediaScope*`, `TextField.kt`, `ListItem.kt`, `PhoneNumberField.kt`, `EventTargetListener.kt`). The catalog's screenshots match except `network-image` (both themes), which this change doesn't touch either; `home` was recorded again for the new card.

**In the working tree since the evening of 2026-11-10, not committed** (the developer hasn't read it yet):
- **Photo picker on macOS.** It opened and then lost most photos: the panel offers every image type, and Skia, which re-encoded the file on the JVM, reads no HEIC, AVIF or TIFF, so `toJpeg()` gave null and nothing happened. `MacWindow.chooseImage(maxSide, quality)` now returns the JPEG itself, made by Image I/O in `appkit`'s `Jpeg.kt`; `Jpeg.jvm.kt` is gone ([photo picker](design/designsystem.md#components)). Run in the catalog: JPEG, PNG, HEIC (also 6000 × 4000, which comes as 2048 × 1366), TIFF and AVIF arrive, a JPEG with EXIF orientation 6 arrives upright, Escape cancels, a second pick works. SVG is offered and still doesn't arrive (Image I/O doesn't read it).
- **`NSMenu` popup:** works in the catalog's OptionPicker page (opens at the click, Escape closes it, a choice arrives). The click that showed no menu before wasn't reproduced.
- **`appkit` reshaped** at the developer's request ([AppKit](design/designsystem.md#appkit)): helpers in an `extensions` package (`nativePackage` set, `Interop.kt` gone), properties instead of setters, `ActionFlow` for the events of all three controls, `MacToggle` over a private `ToggleControl` instead of three `when`s, and `popUpMenu(titles, selectedIndex, anchor: MacRect)` without the height.
- **iOS overlays are clipped** ([native overlays](design/designsystem.md#native-overlays)): `OverlayView` in `components`' iosMain, which every iOS overlay now uses, and the screen underneath clipped in `IosNavTransitions`. Run on the iPhone Air simulator with a stand that isn't in the repository.
- Checked the same evening: the app builds with `xcodebuild` (Debug, simulator); `compileIosMainKotlinMetadata` of `components`, `theme` and `shared` and `compileKotlinIosArm64` of the first two pass, as do `theme` for Android and wasm, `catalog-app` and `jvm-app` for the JVM, `components`' 8 JVM tests, `spotlessCheck` and `detekt`. Not run: the catalog's screenshot tests, the other modules' tests, Android and the web as apps.
- **`Checkbox` and `Switch` polished** ([components](design/designsystem.md#components)). The Compose switch is Material 3's `Switch.kt` with the style's values: the pressed thumb, the spring, the state layer, right-to-left and M3's disabled colours were missing; it now matches M3's own pixel for pixel. The Compose checkbox has Material Components for Android's animation (the box grows and fades in, the check fills in from its corner) on Compose's layout and state layer. `IconButton` already was M3's `IconButtonImpl` and didn't change. 58 of the catalog's screenshots were recorded again: 52 only for the bar's two switches (132 to 264 pixels each), the checkbox and switch pages for the disabled look too.
- **Two modules, one package.** `icons` and `components` both use `…designsystem.extensions`, so an `OffsetExt.kt` in each became one JVM class: the catalog died at start with `NoSuchMethodError` (`polar`), which only running it shows (Android should refuse the duplicate at dex merging: not tried). `components`' file is `@file:JvmName("ComponentsOffsetExt")` for now; a package a module, as `appkit.extensions`, would end it.
- Checked after that: `components` compiles for the JVM, Android, wasm and iOS (`compileKotlinIosArm64`, `compileIosMainKotlinMetadata`, `compileCommonMainKotlinMetadata`); its 8 JVM tests, `spotlessCheck` and `detekt` pass; 58 of the catalog's 60 screenshot tests match, `network-image` (both themes) doesn't, as before. Not run: Android, the web and iOS as apps, so the ripple was seen only in a JVM test that passed for a non-Apple platform; a press on the desktop catalog.
- **Colour scheme aligned with Material 3's roles** ([colour roles](design/designsystem.md#colour-roles)). The values stay Telegram's; what changed is which role our code reads: nothing reads `background` or `surfaceVariant` any more (the grouped backdrop is `surfaceDim`, fills are `surfaceContainerHighest`, a sheet is `surfaceContainerLow`), `errorContainer` and the `Fixed` roles no longer fall back to Material's purple baseline, and the chat list lies on `surface`, as the design said, not on the grouped backdrop. The stricter alternative, a five-step ladder of distinct tones, would turn Material's own menus and sheets grey: not done.
- **The option picker is one Compose sheet on every touch platform** ([components](design/designsystem.md#components)), at the developer's request: `ListItem` styled as UIKit's inset grouped cell (measured on iOS 27.2), cards on `surfaceDim`, section titles that scroll with their sections, the list under the bar and the search field at the bottom. Only the section index is UIKit's on iOS (`TableIndexFastScrollerOverride`: an empty table that shows nothing else). The first take, a whole `UITableView` (`TableOptionPickerOverride`), is gone, and so is the override it came through.
- **`PhoneNumberField`** is made of the design system's parts now ([components](design/designsystem.md#components), [prototype](design/phone-field-prototype.html)): a card holding a `ListItem` for the country and a `TextField` for the number, in `TextField`'s sizes and with its ring on touch screens (`isError` reddens it; the phone screen passes it). `TextField` got a `mask` slot for what is still to be typed and `containerColor` in its style. The catalog has a page for it. Open: by day the fields' fill (`F4F4F4`) all but merges with the sign-in backdrop (`EFEFF3`).
- **"Continue in …" on touch screens** ([localization](design/localization.md), [prototype](design/language-suggestion-prototype.html)): no longer an overlay there. The phone and QR screens have a `footer` slot under their action, and `AuthScreen` puts the link into the first step's; a laptop keeps macOS's overlay at the bottom. The link has no ripple (`ripple(false)`, new in `ButtonStyleScope`). `FirstStepFooterTest` checks the places on a phone; seen in JVM renders, not on a device, and the arrival's animation wasn't watched.
- **Test numbers** (`+999`): Telegram's [documented test accounts](https://core.telegram.org/api/auth#test-accounts) (`99966XYYYY` with the code `XXXXX`) no longer sign in. They were disabled for abuse ([tdlib/td#3083](https://github.com/tdlib/td/issues/3083), its maintainer on 2026-01-05: a real phone number is required, and the account has to be created on the test DC with an official mobile app, from iOS's debug menu or Android's beta); the documentation still describes them. Seen here on 2026-11-11 with `jvm-app` on the test DC and with a probe on two random numbers of DC 1 and 2: the number is accepted, the code is `PHONE_CODE_INVALID`. So nothing past the code screen has run on the test DC yet. What stays from the attempt: TDLib has no country for `+999` (`getPhoneNumberInfo` answers `country = null` and an empty calling code), so `DefaultCountryRepository` answers with Telegram for macOS's built-in country, `Test` (`TG`, `+999`, `XXXX X XX`, a satellite for its flag), filled as TDLib fills a pattern (`extensions/PhoneNumberInfoExt`, `PhoneNumberInfoExtTest`); it is not in the picker's list, as on macOS. `PhoneNumberField` writes a number without a calling code right after the plus.
- Checked with it on 2026-11-11: `components` and `feature:auth:impl` compile for the JVM, Android, wasm and the iOS simulator, and `catalog-app` compiles; `components`' 16 JVM tests and `feature:auth:impl`'s pass, as do `spotlessCheck` and `detekt`. The catalog's screenshots were recorded for the new page and for what had gone stale (`option-picker`, the touch `checkbox` and `switch`, `fast-scroller`, `scroll-indicator`): 64 of 66 match, `network-image` (both themes) doesn't, as before. The block was seen in JVM renders only; nothing ran on a device, and `shared` and the apps weren't compiled.
- **`FastScroller` and `ScrollIndicator`** are two components now, both common ([components](design/designsystem.md#components)). `FastScroller` takes a sectioned list to a section: UIKit's index on iOS and elsewhere `ScrollThumb`, internal, which is `ScrollIndicator`'s own bar made to be dragged, after the platform's `android.widget.FastScroller`: it lies over the list's margin, slides in while the list moves and out 1.5 s later, and a dragged thumb names the section in a bubble. One `FastScrollerStyle` holds both looks. `ScrollIndicator` shows where a `LazyColumn` or a scrolling column stands: the system's own on iOS and macOS (`appkit`'s `MacScroller`), and elsewhere a track along the whole edge whose thumb follows the scroll as it happens, Wear OS's in look and Android's scrollbar in size and timing. The picker takes `FastScroller` over its sections and `ScrollIndicator` over a search's matches. A `mobile` source set for `FastScroller` (with a `SectionScroller` expect) was tried and dropped on 2026-11-11: the JVM catalog and tests lost the component. Checked after the last change to them: `components` compiles for the JVM, Android, wasm and the iOS simulator (with both metadata tasks), `appkit` for macOS, and `catalog-app`; `components`' 8 JVM tests and `spotlessCheck` pass, and `detekt` reports nothing in these files. Seen in a JVM test that stepped the clock (not kept): the default indicator at the start, middle and end of a list and its fade, and a drag of the fast scroller with its bubble. Not compiled: `shared`, the apps, `iosArm64`. Not run: the catalog and the apps; neither native indicator has ever run, and the `fast-scroller` and `scroll-indicator` pages have no screenshots (`:catalog-app:recordRoborazziJvm`).
- **`TopBar`** is Material 3's `TopAppBar` by default and a bar with UIKit's sizes on iOS and macOS; both draw UIKit's scroll edge effect with Haze 2.0.1 (new dependency, the release built against Compose 1.12.1) from numbers read on iOS 27.2. `TopBar` takes `windowInsets` now, so a bar in a `Scaffold` no longer lies under the status bar.
- Checked on 2026-11-11: `components` compiles for the JVM, Android, wasm and iOS (with both metadata tasks), `shared` for the JVM, Android, wasm and iOS metadata, `catalog-app` and `jvm-app`; the app builds with `xcodebuild`; `components`' 8 JVM tests, `spotlessCheck` and `detekt` pass. All 60 catalog screenshots were recorded again (the bar is 4 lower in every page); `network-image` still differs from run to run. On the simulator: the picker (above) and the bar beside UIKit's. Not run: Android and the web as apps, the desktop catalog with the new bar, iOS below 26, a device.
- After that, the same night, the picker's list, `ListItem`'s touch look and `ScrollThumb` changed, and only `components` and `catalog-app` were compiled, for the JVM; `components`' 8 JVM tests, `spotlessCheck` and `detekt` pass. Not compiled: Android, iOS and wasm, `shared` and the apps. Not run again: the iOS picker on the simulator. The Material picker and the scroller's motion were seen only in a JVM render with a faked platform. The catalog's screenshots of the scroller's page are stale: record them again (`:catalog-app:recordRoborazziJvm`).

Next task number: **KTG-13**.

**Committed on 2026-11-10 after `afb3131`, not pushed: the design system split, `appkit` and JDK 25** ([design/designsystem.md](design/designsystem.md#modules)):
- `core:designsystem` is `:theme` (every token, media queries, styles, transitions, previews, `KotogramWindow`), `:components`, `:icons` and `:appkit`, as AnilibriaRefresh's design system. Packages didn't move. `KotogramTheme` no longer installs the platform components: `ProvidePlatformComponents` does, at `App`'s root and the catalog's. `PlatformInfo` is public under `@InternalDesignSystemApi`.
- `:appkit` holds AppKit's controls in Kotlin/Native, called from the JVM over FFM through NucleusNativeAccess 0.8.0 ([AppKit](design/designsystem.md#appkit)); JNA is gone. The photo picker opens a sheet instead of a modal panel. 0.8.0 generates broken bridges for a top-level function with a `List` parameter or a `suspend` one: the menu and the panel are methods of `MacWindow`. Worth an issue upstream.
- The catalog stays JVM-only in `catalog-app` (an iOS catalog, `catalog` and `ios-catalog`, was tried and removed on 2026-11-10).
- JDK 25 in every module (`jvmToolchain(25)`, JBR 25 for the desktop apps), `--enable-native-access=ALL-UNNAMED` in both desktop apps and the run-desktop scripts. Android classes are Java 25 bytecode; D8 takes them.
- Transitions are `afb3131`'s: on the desktop the screen underneath is clipped to the part the moving one leaves open and Nucleus clips native views with it; iOS keeps CMP's transitions, and `isSettledInFront` with its hiding is gone on iOS too (the developer's call, 2026-11-10), so iOS waits for a clip of its own (step 15). An earlier local clip on iOS was dropped: Compose iOS doesn't clip overlays (`clipsToBounds = !placedAsOverlay`, the same in 1.13.0-beta02), so the glass of the screen underneath lay over the moving one (iPhone Air simulator, 2026-11-10). The veil doesn't darken native views, and Compose dialogs on macOS lie under them: the developer will make dialogs native.

Checked on 2026-11-09: `shared` compiles for Android, the iOS simulator and the JVM, `web-app` for wasm, the debug APK assembles; 230 JVM tests pass, the catalog's screenshots match except `network-image`, which fails on some runs (Coil decodes on a background thread while the test's clock is frozen; a test `ImageLoader` on the test's dispatcher would make it deterministic). On the desktop, the catalog's AppKit controls draw and act through `:appkit`: glass buttons (a click starts the two-second loading), switches, checkboxes, glass icon buttons and spinners; filmed transitions show native controls sliding with their screen and the covered screen's cut at the edge of the one over it. **Not checked:** the `NSMenu` popup (one click on the country button showed no menu and logged nothing: look first), the photo picker's sheet, and iOS beyond the catalog's buttons and colours pages pushing and popping on the simulator (2026-11-10). detekt's 12 findings and spotless's violations (`core:account`, `core/resources/build.gradle.kts`) were there before the split.

## What KTG-7 changed

- **Design:** [design/multiaccount.md](design/multiaccount.md), including where it differs from the sketch and why.
- **Modules.** `core:tdlib` and `core:model` → `core:account`, which has no UI dependencies. Features keep `{api,domain,data,impl}`. `core:navigation`, `core:designsystem` and `feature:x:api` didn't change.
- **Kept from the UI:** every screen, contract, component, resource, the design system and the navigation. ViewModels keep their logic and lose their annotations and `ObserveAuthorizationStateUseCase`.
- **Koin's DSL replaces annotations and the compiler plugin.** A client declared at runtime can't pass compile safety. `KoinGraphTest` resolves every definition of an account instead.
- **Accounts run at once**, one `TdClient` and one Koin scope each. `shared` provides the scope with `UnboundKoinScope`, and screens use plain `koinViewModel()`. `ClientHolder`, `AccountRepository`, `AccountSessions`, `AccountLifetime`, `UpdateLane` and `AccountPointerStore` are gone.
- **`AccountStore` → `ChatStore`** in `feature:chats:impl`, an `AccountUpdates` follower. Its reducers moved as they were. `options`, `connectionState` and the group maps had no reader, so they went with `SessionReducer` and `GroupReducer`.
- **QR → phone** is only a screen change; submitting the number during QR confirmation restarts the sign-in and the next account sends it, as Unigram does (`LoginEntry.pendingPhoneNumber`). `AccountManager` shows a replacing account only at its first screen, so the restart doesn't flash. `local.properties` has `telegram.test.dc=true` for IDE runs. `PhoneNumberRoute` is gone, and system back on the phone screen no longer returns to QR: its button does. QR from the phone screen past a step restarts it too, as Unigram does.
- **The login flow is a `NavDisplay` of its own** inside the `AuthRoute` entry, over a back stack `AuthViewModel` derives from TDLib (`AuthViewModelTest`). Its steps are `AuthStep` in `feature:auth:api`; the screens use a plain `Scaffold` each. The side effects, `AuthEntry` and `clearSteps` are gone.
- **Navigation is in Koin again**, as in AnilibriaRefresh: `navigation<Route>` and `polymorphic<NavKey>` in each impl module, `koinEntryProvider()` in `shared`. `FeatureNavigation` (KTG-6) is gone.
- **`LoginFlow`** replaces `LoginCapabilities`: `PhoneNumberOnly` on Android and iOS, `QrCodeFirst` on desktop and web, from one `platformLoginFlow` in `feature:auth:data`.
- **QR code** in `core:designsystem` (`component/QrCode`): qrose draws it with shapes of our own (`QrCodeShapes`) that give Telegram for macOS's `QRCode.swift` look (modules with rounded and inner corners, a 9-module cutout for a future icon) and the finders of its matrix animation (compottie, `files/qr_placeholder.lottie`); qrose turns the finder for each corner. `QrCodeGrid` puts both on whole pixels, so the animation's finders and the code's coincide. The code fades in over the animation in 1.2 s, and a new code over the last in 0.2 s, as macOS's image view. Licensing: [licensing.md](licensing.md).
- **Design system** ([design/designsystem.md](design/designsystem.md)):
  - `KotogramTheme.colors`, `.typography` and `.shapes` read M3's `MaterialTheme`; `.spacing` is our own CompositionLocal.
  - Colours are Telegram for macOS's Day Classic and Night Accent as M3 schemes, dynamic on Android 12 and later. Sizes and radii are macOS's.
  - Fonts: the system's SF Pro on Apple platforms, Inter (bundled) elsewhere.
- **`KotogramIcons`** in `core:designsystem`: 51 line icons for sign-in, the chat list, chats, settings and profiles ([design/designsystem.md](design/designsystem.md#icons)). A detekt `ForbiddenImport/designSystem` keeps screens on the design system; feature screens moved from `MaterialTheme` to `KotogramTheme`.
- **`Button`/`TextButton`** (`ButtonState`: enabled, disabled, loading), **`ListItem`** (M3's slots, macOS's insets, grouped positions) and **`RichText`** (TDLib's `FormattedText`, parsed in `core:resources`) in `core:designsystem`. The auth and chat screens use them; `CodeField` has a `supportingText` for its error.
- **`GlassButton`**: the main action of each auth screen. It is UIKit's prominent glass button on iOS 26 and later and the filled `Button` elsewhere ([design/designsystem.md](design/designsystem.md#components)). On iOS it has run only in the catalog on the iPhone Air simulator (iOS 27.2, 2026-11-10): it draws and slides with its screen; nobody has pressed it there. On macOS 26 it is AppKit's glass `NSButton` above the Compose surface (Nucleus's `NativeView` with our `placedAsOverlay`); in the catalog, real clicks press it, light it, click it and show its spinner.
- **Native overlays stay through transitions on macOS** ([design/designsystem.md](design/designsystem.md#native-overlays), 2026-11-10, `afb3131`):
  - Nucleus's `NativeView(placedAsOverlay = true)` now mounts the view in a clip view framed to its Compose ancestors' clip, reported after every frame's layout and committed with that frame.
  - The desktop's transitions clip the screen underneath to the part still seen, in their specs alone. A NavDisplay made to fill its place can't be clipped that way: the root's, inside a `Surface`, takes `wrapContentSize`.
  - The macOS overrides no longer hide while their screen isn't `RESUMED`; on 2026-11-10 `isSettledInFront` went from iOS too.
  - `TransitionsPage` in the catalog. Compose Multiplatform has no answer of its own: it leaves overlays unclipped on purpose, up to `jb-main`.
- **`CodeField`** in `core:designsystem`: the sign-in code as Telegram for macOS's `CodeEntryControl`, on a `TextFieldState` ([design/designsystem.md](design/designsystem.md#components)). `CodeScreen` still uses `OutlinedTextField`.
- **`catalog-app`**: the design system's catalog on the desktop, with Roborazzi screenshot tests of every page (`recordRoborazziJvm`, `verifyRoborazziJvm`; [design/designsystem.md](design/designsystem.md#catalog)).
- **Text fields** in `core:designsystem` (`component/TextField`): `TextField` and `SecureTextField` take only a `TextFieldState`. They have M3's state-based parameters, plus `title` and `suggestion` above the field. On a laptop they look like Telegram for macOS's inputs: 40 high, radius 10, supporting text 10 below and red with `isError`; on touch screens they are 50 high with 17-point text and a focus ring. The auth screens still use M3's `OutlinedTextField`.
- **Start-up as in Telegram's apps:** a blank `SplashScreen`; Android holds its system splash (`core-splashscreen`) while `isStarting()`, i.e. until TDLib reports where the shown account stands, and the web page has the theme's background while the wasm loads.
- **Language packs as a feature** ([design/localization.md](design/localization.md)): `core:account` lost its language classes and got extension points instead (`TdlibOptions`, `AppClient`, `AppStorage`, `AppCoroutineScope`); `feature:language:{domain,data,impl}` keeps the whole chosen pack in memory; `core:resources` reads it through the `Localization` port, without `core:account`, `runBlocking` or a Flow per string; plurals are `<plurals>`; "Continue in …" is part of `AuthScreen`.
- **Media queries and adaptive styles** ([design/designsystem.md](design/designsystem.md#media-queries)): `media/` is androidx-main's `UiMediaScope` (`WindowPosture`, no `platformFeatures`) with the official scopes copied per platform, Google's on Android and CMP 1.13's elsewhere; `MediaQueryInfo` and `style/ComponentStyles` are Material 3's form factor and style stand-in. Every component and the phone, QR and language-suggestion screens have `Default`/`Adaptive` styles with `laptop {}`, every value of their look in the style, passed to their parts as a context parameter; components take one `style` parameter over their default and otherwise only state, as M3's styled `Button` (aosp/4375293). Buttons own their height (50 on touch screens, 36 on a laptop). On touch screens the fields are larger, the phone field a card as on the desktop. `@PreviewKotogramLaptop` and the catalog's Mobile switch show either look. iOS reports no fold: iOS 27.1's hinge API isn't in Kotlin 2.4.20's UIKit.
- **Native controls and the country picker** ([design/designsystem.md](design/designsystem.md#components)): `IconButton` and `GlassIconButton` (UIKit's and AppKit's glass on iOS 26 and macOS 26), `TopBar`, `SearchField` (glass on iOS 26), `FastScroller` (UIKit's index on iOS, `ScrollThumb` elsewhere), `ScrollIndicator` (the system's on iOS and macOS), `BottomSheet` (UIKit's page sheet on iOS; `dismiss()` hides it with its animation), `Checkbox` and `Switch` (AppKit's on macOS, `UISwitch` on iOS), and `OptionPicker` made of them, which the phone screen picks its country with; `KotogramIcons.Cross`. The catalog has a page for each, its own bar is `TopBar`, and it is in the window frame's colour.
- **Kotlin's experimental KEEP features are on everywhere** (root `build.gradle.kts`): collection literals, context-sensitive resolution, explicit context arguments, name-based destructuring (`only-syntax`) and the return value checker (`check`). Context parameters, explicit backing fields, nested type aliases, `@all`, guards and the rest are stable in 2.4. Local type aliases and companion blocks stay off: they mark binaries pre-release, which a release compiler won't read from another module.
- **Desktop window as Telegram for macOS's** (`AppDelegate.swift`, `ApplicationContext.swift`): 700×550 at the centre on start, never smaller than 380×550, no maximum (Nucleus's `minimumSize`). macOS also restores the last frame and, without one, takes 800×650 after the first sign-in; neither is done.
- **Polish:** comments only on hacks and workarounds. Each screen keeps its state, actions and side effects in files of their own, and the splash screen moved to `shared/screen/splash`.
- **New:** a database key per account on Android (Keystore), `android:allowBackup="false"`, and data under `accounts/N/{db,files}`. Old `tdlib/account-N` directories aren't migrated, so an existing install logs in again.

## Left on purpose

- **No UI to add, switch or log out of an account.** There wasn't one before either. `AccountManager` has the operations and tests; the sign-in above the active account is wired in `RootNavigation` but nothing opens it.
- **Push** isn't ported (D3). **iOS** has no database key. See the design's "Not ported".
- **`build-logic`**: the build files still repeat about 40 lines each.

## What exists

- **`feature:auth:{api,domain,data,impl}`**: the login flow.
- **`feature:chats:{api,domain,data,impl}`**: the chat list is real: `ChatStore`, `DefaultChatRepository`, `ChatListViewModel`, a memoising `ChatListRowMapper`, `loadChats` paging. No avatars yet. The chat screen only shows its title: history is M2.
- **Web:** `web-app` (`wasmJs`), worker in `core/account/worker`, one tab at a time through `navigator.locks`.
- **`feature:language:{domain,data,impl}`**: the app's language, "Continue in …" through `feature:auth:impl`.
- **`feature:media:{domain,data}`**: TDLib files for images: `FileRepository` (`downloadFile`, waits on `updateFile`; `readFilePart`), and each account's Coil `ImageLoader` with `TdlibFileFetcher` and `TdlibFileKeyer`; `NetworkImage` in `core:designsystem`. Nothing shows a TDLib image yet: chat avatars are next.
- **Tests:** `AccountManagerTest` and `AccountRegistryTest` on a fake TDLib, `ReduceTest` and `UpdateCoverageTest` in `feature:chats:data`, `DefaultLanguageRepositoryTest` on a fake `AppClient`, `PluralFormTest` and the `Localization` tests, `KoinGraphTest` on real TDLib.

**Not checked: nothing past the login screen has run anywhere,** and KTG-7 hasn't run at all. By hand on a test-DC account (`-Ptelegram.test.dc=true` keeps away from real data): log in, see the list, restart the app, QR → phone → QR on desktop (the same QR code), and a number submitted from QR.

## Decisions

- **D1:** generated DTOs are the domain model.
- **Multi-account (2026-11-05):** the design above; it replaces the accepted accounts design and the module layout of KTG-6.

Waiting on the developer: **D3, push.** Log in at my.telegram.org and check whether a third-party `api_id` can upload FCM/APNs credentials. Nobody could verify it from outside. It decides the whole notification design.

## Next steps, in order

0. KTG-13: the developer decides on §3's structural part. Then the desktop app through start, switching and adding an account (`run-desktop`, without signing in), push, and a PR. The next task number is KTG-14.
1. The online status and the network type ([research/online-status.md](research/online-status.md)): `online` true while the app is in front, for the account on display, and `setNetworkType` on every change of the network. Then check on the phone that the list is fresh right after the background.
2. Spoiler dust on the phone (release build): a resting list with a spoiler in view, on 120 Hz. `top -H` for the threads, `dumpsys gfxinfo` for the frames and `debug.hwui.show_dirty_regions` for the frame's damage, against the emulator's numbers in [research/spoiler-dust-rendering.md](research/spoiler-dust-rendering.md). Then the same question on the iPhone: what a frame of the chat list costs with dust in view decides whether `CAEmitterLayer` is worth a resting layer of its own.
3. Read and commit the working tree (above): the photo picker's Image I/O, `appkit`'s new shape, `OverlayView` and `IosNavTransitions`, `Checkbox` and `Switch`, the colour roles, the iOS option picker and `TopBar` with Haze. Then: let the chat list scroll under its bar (`rememberTopBarScrollBehavior`), measure AppKit's toolbar for the laptop bar, and look at the desktop catalog's bar.
4. Look at the release build on the iPhone: the country picker (page sheet, glass search at the bottom, the A–Я index), `GlassIconButton`, `UISwitch` and `GlassButton`'s glass. Then a PR for KTG-7.
5. A small account menu in the chat list (add, switch, log out), so multi-account can be tried by hand.
6. Try it with a real account, and get D3.
7. Finish M1: avatars (`FileStore`, `FileDownloads`, Coil fetcher, §7 of [messaging-core.md](design/messaging-core.md)), folders, typing, scope mute settings. Its entities use the old names: `FileStore` and the like become `AccountUpdates` followers.
8. M2: `ChatHistory` (design §6).
9. Web: `index.html` has no favicon.
10. Languages: a list in settings, and a message when a switch fails ([design/localization.md](design/localization.md), "Not done yet"). Measure the pack's load on a slow Android phone (`LanguageRepository` logs it).
11. The other auth screens onto `TextField` and `CodeField`, with each `TextFieldState` in the ViewModel as on the phone screen.
12. Nucleus's `placedAsOverlay`: open a GitHub discussion (their rule for features), then a PR to `nucleus-3.0` (Windows and Linux ignore the flag for now; the old `NativeView` signature is kept as a hidden overload). The clip and the transaction taken after the layout are part of it, or a second PR; the second changes the views under the surface too, which then move with their frame, not one later.
13. The Nucleus work is pushed to the fork `github.com/xephosbot/Nucleus` (public, as every fork of a public repository is), branch `feature/native-view-overlay`, three commits over `nucleus-3.0@50f64808` (the transaction's order, the overlay, and the test that reproduces the first). A pull request to NucleusFramework/Nucleus opens from there. `xephosbot/Nucleus-private` is an earlier private copy of the same branch that GitHub doesn't count as a fork: it can be deleted.
14. Look at the transitions by eye on macOS. On the display's frames the native controls and Compose's picture move together; what is left to see is the veil, which dims the screen underneath but not its controls.
15. iOS overlays: the clip is in the working tree (above). Left: the back swipe, a press on a glass button and a real device, and a report to Compose Multiplatform (the rule is in [native overlays](design/designsystem.md#native-overlays)). Native popups on the desktop (`NativePopupLayers`), so a sheet or a menu drawn in the scene isn't under the controls.

## What is not done, or weak

- [01-landscape.md](research/tdlib-survey/01-landscape.md) is a scripted classification, not the verified catalog that was planned. Only the Kotlin clients in report 02 were read.
- §6's table "everything else a chat screen needs" comes from Pingogram and hasn't been reviewed against the design.
- The clones (66 GB) exist only on the first Mac, in a temporary folder. `inventory.tsv` lists every repository.

## Also true

- **APK size** (2026-11-08): debug 120 MB, R8 release 94.6 MB, of which TDLib for four ABIs is 89.6 MB (already stripped) and the dex 3.9 MB. arm64-v8a alone would be about 28 MB: ABI splits or an App Bundle.
- `ios-app.xcscheme` has an uncommitted change from 2026-11-07 22:17 that drops Archive, Test and Profile from the shared scheme; it was left out of the commit.
- Builds run with `--no-daemon -Pkotlin.compiler.execution.strategy=in-process`: the developer's 16 GB Mac swaps with Android Studio and leftover daemons.
- `docs/research/`, `docs/design/sessions.md`, `accounts.md` and `messaging-core.md` use older module and class names and are kept for the reasoning.
- **Nucleus is the fork's `feature/native-view-overlay` over the release `3.0.0-dev-202611061347`** (2026-11-10, both Macs): branch `feature/native-view-overlay` of `github.com/xephosbot/Nucleus`, cut from `nucleus-3.0` at `50f64808`, with `placedAsOverlay`, the clip and a headful case (`./gradlew :decorated-window-tao:taoHeadfulTest -Dnucleus.tao.headful.filter=#920`). Only `decorated-window-tao` is built locally; every other module comes from Maven Central. The release is that commit's code (only an example's build file differs), so no Rust is needed: the native libraries come from its jars (the second Mac, `~/StudioProjects/Nucleus`, remote `xephosbot`) or from CI artifact `natives-macos` of `50f64808` (the first Mac, `~/AndroidStudioProjects/Nucleus`, remote `fork`), under `src/main/resources/nucleus/native/`. `clang` rebuilds `libnucleus_tao_macos_native_view.dylib` for arm64 and x86_64 with `build.sh`'s flags, `~/Library/Caches/nucleus/native` is cleared, and `CI=true GITHUB_REF=refs/tags/v3.0.0-dev-202611061347 ./gradlew :decorated-window-tao:publishToMavenLocal --no-configuration-cache` puts that one module over the release's in `mavenLocal()`, with `sdk.dir` in the clone's `local.properties`. The first Mac's own uncommitted `placedAsOverlay` is gone (2026-11-10).
- **`tdlib-kmp` is `1.8.69-1.0.0-alpha02` from Maven Central** in the repository since `afb3131`. **`1.8.69-1.0.0-alpha03` comes from Maven Central since 2026-11-13 (the top of this file).** On the second Mac (2026-11-12) it is branch `bugfix/td-receiver` of `~/StudioProjects/tdlib-kmp`, cut from the tag `v1.8.69-1.0.0-alpha02`, six local commits (not pushed), `./gradlew publishToMavenLocal` there; `gradle/libs.versions.toml` points at it in the working tree only. The first Mac's alpha03 of 2026-11-07 was replaced on 2026-11-12 by a build of this branch with two more local commits (the top of this file). Its API is alpha02's. Inside: `TdObject`'s serializer is built once (the serialization plugin caches none for a sealed interface, so every event built a `SealedClassSerializer` over 2280 classes, 1.5 ms on the JVM, in a 54659-unit method ART refuses to compile); requests are sent under the lock that hands out their `@extra`, so they reach TDLib in the order they were made; `@extra` and `@client_id` are read off the event's end, where TDLib's `ClientJson` appends them (the whole object otherwise), and the event is decoded from the string, half the time of a `JsonElement` tree; an answer is decoded by its request on `Dispatchers.Default`; `receive` takes a queued event on the caller's thread (2 µs an event in a burst against 5 to 13 with a thread hop); each update class has a flow of its own, so `updatesOf<T>()` resumes only its collectors (40 idle `UpdateFile` collectors cost 0.3 s of CPU over 200000 updates against 4 s). Release builds on the API 29 emulator with the developer's account, the first 25 s after a cold start: alpha02 28.0 s of CPU (14 on `Dispatchers.Default`, 4 of GC) and the activity up in 1.9 to 2.1 s; alpha03 13.7 s (1.1 and 0.1) and 0.7 to 0.8 s; alpha03 with TDLib's log at 2 instead of the default 4, 7.7 s and 0.4 s.
- **Performance pass (2026-11-12):** TDLib's log is at level 2 by default (`tdlib.log.verbosity` in `core/account/build.gradle.kts`; 4 for debugging in `local.properties`): at 4 it sent 26 to 28 thousand lines to logcat in the first 25 s and took 6 of alpha03's 13.7 s of CPU (TDLib's own threads 3.6 to 4.2 s against 0.07). The chat list no longer waits for custom emoji and forum topics before it shows the next rows: `ChatListViewModel` fetches them from a conflated channel of the latest rows, and the rows flow is conflated after `flowOn`, so a backlog of stale lists is skipped. `MemoizingRowMapper` hands back the same list when no row changed, and a row's inputs are compared without temporary lists. A row's date no longer builds four ICU formatters of its own: `rememberDateFormats` shares one `DateFormats` a language, region and clock. The dust is cheaper and isolated ([design/designsystem.md](design/designsystem.md#components)), but in Compose a spoiler in view keeps the list drawing at the screen's rate, and each frame redraws the whole window: on the developer's phone (SM-G990E, Android 16, 120 Hz) 1.7 ms on the UI thread, 3.6 on the RenderThread and about 5.7 of GPU a frame; with no spoiler in view the list draws nothing. That pass's answer, `SurfaceControl` layers drawn by a GL thread, was replaced the same night (the top of this file): the dust now stays in Compose and a frame of it draws only its own rect. Release builds on that phone, the first 25 s after a cold start: alpha02 with log 4 and the old dust 49.9 s of CPU (24 to 27 on `Dispatchers.Default`, 4.3 of GC), the screen up in 2.0 to 2.6 s; this pass 25.6 s (1.3 and 0.3) and 0.4 to 0.6 s. A few seconds after a start with spoilers in view the old build drew about 60 frames a second, 26 to 40 % of them janky, the new one 127 with under 1 %; scrolling, 3.4 against 0.7 % janky. The old build showed the interface in Ukrainian with `ru-RU` set for the system and the app, the new one in Russian; not looked into. LeakCanary 2.14 is in the debug build: on the API 29 emulator without an account (sign-in, the country sheet, recreation by font scale, background, back) it found no leak, nor in the chat list with an account. Found, not fixed: on the phone number screen the hint "phone number" draws over "+998" (API 29 emulator); `DefaultFileRepository` subscribes to `UpdateFile` once per download (with alpha03 they wake only for `UpdateFile`; routing by file id would leave one).
