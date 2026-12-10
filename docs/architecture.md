# Kotogram — Architecture

Status: **accepted**, with DI, the store, lists and ViewModels reworked in KTG-13 ([design/architecture-rework.md](design/architecture-rework.md)). Accounts are in [design/multiaccount.md](design/multiaccount.md), TDLib's gateway in [design/telegram-core.md](design/telegram-core.md). The naming and navigation rules are borrowed from the user's AnilibriaRefresh project (`AGENTS.md`, `shared-ui/navigation`) and Now in Android, adapted to Kotogram.

Stack: Kotlin 2.5, CMP 1.13.0, Metro 1.6.1, Navigation 3, TDLib via `tdlib-kmp`. Targets: Android, iOS, JVM desktop, web (`wasmJs`).

Legend: **[V]** verified against sources (library sources and docs, reference projects). **[U]** unverified, check before relying on it.

---

## 0. Decisions (TL;DR)

1. **`core:telegram` is the only way to TDLib** ([design/telegram-core.md](design/telegram-core.md)). Its `api` has the repository interfaces, its `impl` the repositories, the store and the accounts. A feature is screens only: `api` (navigation keys and `navigateTo…` extensions) and `impl` (screens, ViewModels, navigation entries). `impl` sees other features only through their `api`.
2. **One assembly point**, `:shared`: the platform `AppGraph`s, the root `NavDisplay` and the iOS framework. The platform shells `:android-app`, `:jvm-app` and `:web-app` only create the graph and host the UI.
3. **DI is Metro.** Annotations and a compiler plugin check the graph at compile time (§2).
4. **Each Telegram account is an `AccountGraph`**, a Metro graph extension with its own `TdClient` on one shared `TdLib`. Sign-in is an account graph too. All accounts run at once, and the UI shows one. `Accounts` owns their lifetimes: it reconciles the registry with the open graphs, follows each one's authorization state and closes them in a fixed order. See [design/architecture-rework.md](design/architecture-rework.md) §3.
5. **Navigation is Navigation 3, as in AnilibriaRefresh**: each feature's `impl` contributes an `EntryProviderInstaller` (its entries, the `SerializersModule` of its keys, its deep link matchers), and `AppGraph.entryProviderInstallers` gives the set. `shared` reads the graph through `LocalAppGraph` (the KotlinConf app's) and builds from the set, once per graph, the entry provider, the keys' module and the deep links (`rememberEntryProvider`, `rememberNavSerializersModule`, `rememberDeepLinkMatchers`, after AnilibriaRefresh's `koinNavSerializersModule` and Koin's `koinEntryProvider`). One `Navigator` (`LocalNavigator`) per account keeps a saved back stack per top-level route ([design/navigation.md](design/navigation.md), 2026-12-10).
6. **Naming follows AnilibriaRefresh**:
   - `XRoute` is a navigation key;
   - `XScreen` is the stateful composable, `XScreenContent` the stateless one;
   - the screen contract is `XScreenState`, `XScreenAction` and `XScreenSideEffect`, and the ViewModel
     exposes a single `onAction`;
   - navigation callbacks are named `on[Target]Click`.

---

## 1. Modules

```
:android-app                 Android shell: Application, Activity
:jvm-app                     Desktop shell: main(), Nucleus window
:web-app                     Web shell: main(), ComposeViewport, index.html
:catalog-app                 Desktop catalog of core:designsystem, Roborazzi screenshot tests
:shared                      ASSEMBLY POINT: the platform AppGraphs, root App composable with the account graphs, iOS framework
ios-app/                     Xcode project, thin Swift host (not a Gradle module)

:core:telegram:api           what features see: repositories' interfaces, AccountScope, LoadedList, PagedContext, Loadable, TelegramError
:core:telegram:impl          the only module with TdClient: the account registry and Accounts, the account graph and store, managed operations, platform storage, web worker; no UI
:core:navigation:api         NavKey, Navigator, LocalNavigator, navigation helpers
:core:navigation:impl        rememberNavigator, NavigationState, deep links
:core:designsystem:theme     KotogramTheme and every token, media queries, styles, transitions, previews, desktop window
:core:designsystem:components components used by 2+ features, their native variants, ProvidePlatformComponents
:core:designsystem:icons     KotogramIcons
:core:designsystem:appkit    AppKit's controls in Kotlin/Native for the JVM on macOS (FFM, NucleusNativeAccess)
:core:platform:{macos,windows,linux} each OS's system APIs without UI in Kotlin/Native for the JVM (FFM, NucleusNativeAccess, one native target a module): the network
:core:resources              every string, StringResource, the Localization port, markup and plurals, localising extensions of TDLib's classes
:core:media                  the image pipeline after iOS's PhotoResources: Coil over core:telegram:api's files, each account's ImageLoader

:feature:<name>:api
:feature:<name>:impl
```

`core:telegram:api` exposes TDLib's generated classes through `api(libs.tdlib.client)`, which are the domain model everywhere.
`core:telegram:impl`'s source sets split on where TDLib runs: `nonWebMain` (in the process) and `webMain` (in a Web Worker).


### 1.1 Dependency rules

| Module | May depend on | Must not contain |
|---|---|---|
| `core:telegram:api` | `tdlib-client` (the DTOs), Arrow, coroutines, Metro's runtime | Compose, `io.xbot.tdlib.client.*` |
| `core:telegram:impl` | `core:telegram:api`, `tdlib-client`, Metro, DataStore | Compose, anything feature-specific |
| `core:media` | `core:telegram:api`, Coil's core, Metro, Okio | Compose, `io.xbot.tdlib.client.*` |
| `feature:x:api` | `core:navigation:api`, serialization | screens, ViewModels, logic |
| `feature:x:impl` | its `api`, other features' `api`, `core:telegram:api`, `core:designsystem:components` and `:icons`, `core:resources`, `core:navigation:api` | other `impl`, `core:telegram:impl`, `io.xbot.tdlib.client.*` |
| other `core:*` | other `core:*`, no cycles | anything feature-specific |
| `shared` | everything | business logic |
| `android-app`, `jvm-app`, `web-app` | `shared` | DI declarations, UI |
| `catalog-app` | `core:designsystem:components` and `:icons` | features, `shared`, TDLib |

- A feature's `impl` sees `core:telegram:api` only. They meet in the Metro graph `shared` creates. A detekt `ForbiddenImport` keeps `io.xbot.tdlib.client.*` out of everything but `core:telegram:impl`.
- A feature is screens only (decided 2026-12-05): its data is in `core:telegram`, as iOS's UI modules leave theirs in TelegramCore.

---

## 2. Dependency injection (Metro)

The design and what the move taught are in [design/architecture-rework.md](design/architecture-rework.md) §2 and §13 (M1–M7).

- **An `AppGraph` per platform** in `shared` (`createAppGraph`; Android's takes `Context`).
- **An `AccountGraph` extension per TDLib client** in `core:telegram:impl`, created through `AccountGraph.Factory` and closed by `Accounts` after its client. It starts itself: `@OnGraphInit` runs `AccountStartup`.
- **Classes are `@Inject`**, with `@SingleIn(AppScope::class)` or `@SingleIn(AccountScope::class)`, and contribute themselves: `@ContributesBinding`, `@ContributesIntoSet`, `@ContributesIntoMap`.
- **What isn't a constructor is `@Provides`** in a `@BindingContainer`, one per area. Platform bindings live in platform source sets: `@ContributesBinding` on an own platform class, otherwise a `{Platform}{Area}Bindings` container (`{Platform}EnvironmentBindings` for what tests replace), as the KotlinConf app.
- **Visibility.** `metro.generateContributionProviders=true`, so an implementation behind an interface stays `internal`. A type others inject by its concrete type is public, with `internal` members. A contributed class that is also injected by its own type needs `@ExposeImplBinding`.
- **ViewModels** are `@ContributesIntoMap(AccountScope::class)` with `@ViewModelKey`, or assisted for a `SavedStateHandle` or arguments. Entries call `metroViewModel()` and `assistedMetroViewModel()`. The shell provides `LocalMetroViewModelFactory` per account.
- **Startup** that must run with the graph is `@OnGraphInit` on a contributed interface.
- **Followers of TDLib** are `ManagedOperation`s in the account graph. `AccountStartup` subscribes the store first, then them, and only then sends the options and `setTdlibParameters`.
- Metro checks the graph at compile time. `AppGraphTest` checks what it can't on real TDLib, and impl's tests use `TestAppGraph`.

---

## 3. Navigation (Navigation 3)

### 3.1 `core:navigation:api`

```kotlin
interface NavKey : androidx.navigation3.runtime.NavKey

interface TopLevelNavKey : NavKey

interface Navigator {
    val backStack: List<NavKey>
    val currentDestination: NavKey?
    val currentTopLevelDestination: TopLevelNavKey?
    fun navigate(key: NavKey)
    fun navigateBack()
}

val LocalNavigator = compositionLocalOf<Navigator> { error("No navigator provided") }
```

Copied in shape from AnilibriaRefresh. A tab's title and icon stay in the shell (`navigationBarItems`), not in the key;
`ExternalUriNavKey` is added when a screen opens links outside the back stack.

Each feature's `SerializersModule` registers its keys with `polymorphic(NavKey::class)`, and `shared` joins them into the one that saves the back stack.

### 3.2 A feature

`feature:chats:api`:

```kotlin
@Serializable
data class ChatRoute(val chatId: Long) : NavKey

// extensions/NavigatorExt.kt
fun Navigator.navigateToChat(chatId: Long) = navigate(ChatRoute(chatId))
```

`feature:chats:impl`, `navigation/ChatsNavigation.kt`:

```kotlin
fun EntryProviderScope<NavKey>.chatsEntries() {
    entry<ChatSearchRoute>(metadata = ListDetailSceneStrategy.listPane()) {
        val navigator = LocalNavigator.current
        ChatSearchScreen(
            viewModel = metroViewModel(),
            onClose = dropUnlessResumed { navigator.navigateBack() },
            onChatClick = navigator::navigateToChat,
        )
    }
}

val chatsNavKeys: SerializersModule = SerializersModule {
    polymorphic(NavKey::class) {
        subclass(ChatSearchRoute::class)
    }
}
```

`shared` composes the entries (`authEntries()`, `chatsEntries()`, `settingsEntries()`) and the keys (`AccountNavKeys`).

- Other features navigate here **only** through `navigateTo…` extensions from `api`.
- **Clicks that navigate go through lifecycle's `dropUnlessResumed`** where they happen (a row's `onClick`, an entry's
  `onClose`), so a double tap during a transition doesn't push twice.
- Screens never touch the `Navigator`; only entries do.

### 3.3 `core:navigation:impl` and the app

- `rememberNavigator(startRoute, topLevelRoutes, serializersModule)` returns the `DefaultNavigator`. Each top-level
  route's back stack is a `NavBackStack` saved with `SavedStateConfiguration { serializersModule = … }`, so it survives
  configuration changes and process death. On iOS and desktop that call **requires** a `SerializersModule`
  registering every `NavKey` subtype, and throws otherwise **[V]**.
- `AccountNavKeys` joins the features' `SerializersModule`s. Only keys that can reach the back stack are registered.
- `shared` provides `LocalNavigator` and renders
  `NavDisplay(backStack = navigator.backStack, onBack = navigator::navigateBack, entryProvider = entryProvider { … })`,
  with `rememberSaveableStateHolderNavEntryDecorator()` and the ViewModel-store entry decorator.
- **The root is state-driven.** `KotogramApp` shows the active account, and splash, auth and main follow its
  authorization state (`routeOf`). Auth → main replaces the back stack's root with
  `setRoot`, so popped entries clear their ViewModels. An account switch disposes the whole subtree.
- **A flow driven by an outside state has a `NavDisplay` of its own, over a derived back stack.** The login
  flow is one entry, `AuthRoute`; inside it `AuthScreen` shows the stack `AuthViewModel` holds, worked out from
  TDLib's state: the entry screen, and the current step on top unless the user went back from it. As in the
  recipes (`multiplestacks`, `conditional`), the state holder changes only on actions and the display only shows
  it. There are no navigation side effects, and nothing to restore: the stack follows TDLib after process
  death too, so its keys (`AuthStep`) are neither `NavKey`s nor saved. Back handlers are LIFO, so a handler
  around the account's `NavDisplay` is composed before it. Own design from Navigation 3's pieces: there is no
  recipe with a nested `NavDisplay`.
- **Done on 2026-12-10:** a back stack per top-level route (AnilibriaRefresh's `NavigationState`), and deep links
  through `ExternalUriHandler` and `DeepLinkListener` with the features' `DeepLinkMatcher`s (none yet).
- **Later:** Telegram's links through TDLib's `getInternalLinkType`; a `requiresLogin`-style interceptor, when needed.

---

## 4. Data: `core:telegram`

- **Models** are TDLib's generated classes (`io.xbot.tdlib.api`), not copies. Own types only for what TDLib doesn't have: `AccountRecordId`, `ChatListEntry`, `LoadedList`, `Loadable`, errors.
- **Repositories** are interfaces in `core:telegram:api`: `Flow` to observe and `suspend` commands that return `Either<…Error, T>`. Implementations are `Default{Noun}Repository` in `core:telegram:impl`, bound in the account graph.
- **The store**, `AccountClient.Store`, is one `AccountState` per account. `AccountClient`, a tdlib-kmp `SuspendTdClient`, applies TDLib's updates to it on TdLib's thread, in TDLib's order, and the account's own writes are named transforms of a slice. Followers react to TDLib's events through `updatesOf`. See [design/architecture-rework.md](design/architecture-rework.md) §4–§5.
- **Lists** iOS keeps as contexts are `PagedContext`s, whose pages live in the store while viewed ([design/architecture-rework.md](design/architecture-rework.md) §6).
- **A ViewModel calls repositories directly.** There are no use cases.

---

## 6. Presentation layer

### 6.1 Package layout (`com.xbot.kotogram.feature.<feature>.impl`)

```
di/
  <Feature>ImplModule.kt              # keys, navigation<Route> entries and ViewModels
navigation/
  <Feature>Routes.kt                  # the feature's own keys, when it has some
screen/
  <screen>/                           # one folder per screen, always (also for one-screen features)
    <Screen>Screen.kt                 # stateful XScreen + stateless XScreenContent + previews
    <Screen>Components.kt             # optional: pieces used only by this screen
    <Screen>ViewModel.kt
    <Screen>ScreenState.kt
    <Screen>ScreenAction.kt
    <Screen>ScreenSideEffect.kt       # only when the screen has one-off events
component/                            # optional: composables shared by 2+ screens of this feature
```

`:shared` follows the same layout for its own screen: `navigation/SplashRoute.kt`, `screen/splash/SplashScreen.kt`;
`root/` holds the account host.

- **TDLib work stays in `core:telegram:impl`**, the only module that sees `TdClient`. A feature's `impl` reads repositories from `core:telegram:api`.
- Strings live only in `core:resources`, as in AnilibriaRefresh. State carries text as its `StringResource`; a feature's own types (`AuthError`) get theirs in the feature's `impl` `extensions`, since `core` sees no feature.
- No `ui/`, `util/` or `utils/` folders. Helpers live next to the screen that uses them.
- Platform code (`expect`/`actual`) mirrors the same package path in `androidMain`/`iosMain`/`jvmMain`.
- Everything is `internal` except the entries function and the `SerializersModule`.

### 6.2 Where a composable lives

1. Used by one screen: `screen/<screen>/`, `private` or `internal`.
2. Used by 2+ screens of the feature: `component/`, `internal`.
3. Used by 2+ features: `:core:designsystem:components`, `public`.

### 6.3 Screens

```kotlin
// Stateful
@Composable
internal fun PhoneScreen(
    viewModel: PhoneViewModel,
    onQrLoginClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.collectAsState()
    viewModel.collectSideEffect { /* one-off events */ }
    PhoneScreenContent(state = state, onAction = viewModel::onAction, onQrLoginClick = onQrLoginClick, modifier = modifier)
}

// Stateless
@Composable
private fun PhoneScreenContent(
    state: PhoneScreenState,
    onAction: (PhoneScreenAction) -> Unit,
    onQrLoginClick: () -> Unit,
    modifier: Modifier = Modifier,
)
```

- `XScreen` (or `XPane` for an adaptive pane) takes the ViewModel as a required parameter, which the entry
  resolves with `metroViewModel()`. It collects state, receives navigation callbacks and
  never touches the `Navigator` or the graph.
- `XScreenContent` takes `state`, `onAction` and the navigation callbacks. It has no ViewModel and is
  previewable.
- A screen with nothing to hold (`PremiumPurchaseScreen`, `SplashScreen`) is only a stateless `XScreen` with
  its preview. A flow host (`AuthScreen`) has no `XScreenContent`: its `NavDisplay` entries resolve ViewModels.
- Every screen has a `private` `XScreenPreview` under its `XScreenContent`, annotated `@PreviewKotogram`
  (`:core:designsystem:theme`: `@PreviewLightDark` plus a `@PreviewWrapper` with `KotogramTheme` and a `Surface`, so
  the preview calls only the content). States come from a `private class XScreenStateProvider :
  PreviewParameterProvider<XScreenState>` in the same file, one value per state worth seeing (empty, filled,
  in progress, error). A screen with a laptop look has `XScreenLaptopPreview` too, annotated
  `@PreviewKotogramLaptop`, which calls `XScreenPreview` ([design system: previews](design/designsystem.md#previews)).
  Presentation modules add `androidRuntimeClasspath(libs.compose.ui.tooling)`.
- Adaptive layout decisions are made by the caller (the nav entry), not by the screen.
- Parameter order follows the Compose API guidelines: required parameters, then
  `modifier: Modifier = Modifier`, then optional parameters, then the trailing content lambda.
- Lazy lists set `key` and `contentType`.

### 6.4 ViewModels

```kotlin
internal class ChatViewModel(
    @Assisted chatId: Long,
    repository: PeerRepository,
) : ViewModel() {
    val state: StateFlow<ChatScreenState> = repository.chat(chatId)
        .map { ChatScreenState(title = it.value?.title.orEmpty()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ChatScreenState())
}
```

- **Its public surface** is `state` and a single `fun onAction(action)`. Screens collect with `collectAsStateWithLifecycle()`.
- **State that only follows repositories** is `stateIn(viewModelScope, WhileSubscribed(5_000), …)`. State that commands write too is a `StateFlow` with an explicit backing field, and the work that follows repositories runs in `init`, or in a `channelFlow` that `stateIn` collects while the screen does.
- **Commands** are functions that launch in `viewModelScope`.
- **Outcomes are state**: an error, or a step done (`PhoneScreenState.isSubmitted`), that the screen acknowledges with a call such as `onSubmitShown()`. There are no side effects.
- **A component with logic of its own** gets its own ViewModel, `{Component}ViewModel` with `{Component}State` and `{Component}Action`, in a store of its own (`rememberViewModelStoreOwner()`), cleared when the component leaves the composition. `AuthScreen` hosts `LanguageSuggestion` so.
- **No Compose types and no `Navigator`**, except a screen's `TextFieldState`. The ViewModel owns it in its `SavedStateHandle` (`saveable(TextFieldState.Saver)`), edits it, and follows it with `snapshotFlow` (decided 2026-11-08).

---

## 7. Naming reference

| Thing | Pattern | Example |
|---|---|---|
| Navigation key | `{Feature}Route`, `{Screen}Route` (`@Serializable`, implements `NavKey`) | `ChatRoute(chatId)` |
| Navigation helper | `Navigator.navigateTo{Target}()` in `api/extensions` | `navigateToChat(chatId)` |
| Flow-internal step (not a NavKey) | `{Flow}Step` | `AuthStep.Code` |
| Stateful composable | `{Screen}Screen` or `{Screen}Pane` | `PhoneScreen` |
| Stateless composable | `{Screen}ScreenContent` | `PhoneScreenContent` |
| Screen-private pieces | `{Screen}Components.kt` | `PhoneComponents.kt` |
| State | `{Screen}ScreenState` | `PhoneScreenState` |
| Action | `{Screen}ScreenAction`, sealed, entries `On{Something}` | `PhoneScreenAction.OnCountrySelect` |
| Side effect | `{Screen}ScreenSideEffect` | `PhoneScreenSideEffect.Submitted` |
| ViewModel | `{Screen}ViewModel` (or `{Feature}ViewModel` when one serves several screens) | `PhoneViewModel` |
| Navigation callback | `on[Target]Click`: name the target, not the layout role | `onChatClick`, `onQrLoginClick`, `onBackClick` |
| Repository | `{Noun}Repository`, impl `Default{Noun}Repository` | `DefaultAuthRepository` |
| Binding container | `{Area}Bindings` | `StorageBindings` |
| A feature's screens | `EntryProviderScope<NavKey>.{feature}Entries()` | `authEntries()` |
| Scope | a qualifier | `AccountScope` |
| Boolean state | `is…`, `can…`, `has…` | `isSubmitting`, `canSubmit` |

## 8. Code style

Androidx habits, applied:

- **Abstraction first.** Interface, then `Default…` in its own file. Read from the top, not from the implementation.
- **Narrow read interfaces.** Expose a `StateFlow`, keep the `MutableStateFlow` private.
- **Delegation over inheritance chains.** `ChatListRowMapper : RowMapper<…> by MemoizingRowMapper(…)`,
  `ChatsReducer : Reducer by CompositeReducer(…)`.
- **One responsibility per class.** A new entity is one more reducer in the list, not one more branch.
- **Extensions live in each module's `extensions` package, one `<Receiver>Ext.kt` per receiver type** (`ErrorExt`, `TdSenderExt`,
  `NavigatorExt`), never `util/`. A private member extension that is an implementation detail of one class stays in that class.
- **A platform's containers live in its `di` package**; a platform class stays with its entity and contributes itself.
  `expect`/`actual` is only for platform functions outside the graph (`core:resources`' date formats).

- Prefer `internal`. Feature implementation details, repository implementations and helpers **must**
  be `internal`.
- Common dependencies go in the top-level `dependencies { }` inside `kotlin { }`; platform ones in
  `sourceSets.<platform>Main.dependencies`. Use `api(...)` only when the types appear in the module's
  public API.
- Before committing, run `./gradlew spotlessApply`, then `:detekt`.

## 9. Status

Current status and open items are in [handoff.md](handoff.md).

---

## Sources

- Metro: [dependency graphs and graph extensions](https://github.com/ZacSweers/metro/blob/main/docs/dependency-graphs.md).
- Now in Android: entries functions and `SerializersModule`s per feature.
- `androidx.navigation3:navigation3-runtime:1.2.0` sources, `RememberNavBackStack.kt`, `EntryProvider.kt`.
- `androidx.datastore:datastore-preferences-core:1.3.0-rc01` wasmJs sources, `PreferenceDataStoreFactory.web.kt`, `WebStorage.web.kt`.
- AnilibriaRefresh: `AGENTS.md`, `shared-ui/navigation/{api,impl}`,
  `shared-ui/feature/title/{api,impl}`.
