# Architecture rework (KTG-13)

Approved and implemented on 2026-12-08, on branch `refactoring/KTG-13-architecture`. §13 logs every step and where the implementation departs from the draft. The draft was reviewed in ten passes (§12).

The developer chose it on 2026-12-08 from three independent reviews: Google's Android guidance with Now in Android, clients over a native SDK (Telegram X, Unigram, Element X), and production KMP apps. Once implemented, it replaces:

- the DI and store sections of [architecture.md](../architecture.md);
- the Store, DI and Repositories rules in CLAUDE.md;
- the store and context parts of [telegram-core.md](telegram-core.md);
- the scopes in [multiaccount.md](multiaccount.md).

## 0. Decisions

1. **DI: Metro.** An `AppGraph` per platform and an `AccountGraph` extension per TDLib client. A spike comes first (§10, step 0).
2. **State: one `AccountState` per account, with no action log.** Own writes are named transforms applied atomically.
3. **Order:** TDLib's updates are applied inline on tdlib-kmp's receive loop. An answer never overwrites what an update carries.
4. **Lists:** lists are slices of `AccountState`, dropped when their last viewer leaves. The message history is a window owned by its screen.
5. **ViewModels:** a plain `ViewModel` with `stateIn(viewModelScope, WhileSubscribed(5_000), …)`. Orbit goes.

Smaller decisions:
- NiA-style entry functions replace Koin's `navigation<>`;
- `ApplicationBindings` is split into three interfaces;
- `BufferedEvents` goes;
- one `cached` helper replaces `askedView` and `refreshedView`.

## 1. Lifetimes

Three nested lifetimes. Each has exactly one owner, and nothing else creates or ends it.

| Lifetime | Container | Owner | Ends |
|---|---|---|---|
| App | `AppGraph` | the platform's entry point | with the process |
| Account: one TDLib client, signed in or signing in | `AccountGraph` | `Accounts` | log-out, removal, quitting |
| Screen | a ViewModel in a Nav3 entry | the entry's `ViewModelStore` | the entry pops, or the account's subtree leaves composition |

No timers and no locks. A lifetime ends when its owner says so, in a fixed order (§3.4).

## 2. Dependency injection (Metro)

### 2.1 App graph

The app graph lives in `shared`, one per platform, as in the KotlinConf app (`AndroidAppGraph`, `IosAppGraph`, `JvmAppGraph`, `WebAppGraph`). Each is a `@DependencyGraph(AppScope::class)` whose factory takes the platform's inputs as `@Provides`:
- Android's `Context`;
- the three shell interfaces that replace `ApplicationBindings`: `ForegroundSignal`, `WebProxyCarrierHost`, `PushTokenSource`.

It holds:
- the app `CoroutineScope` (`SupervisorJob` on `Default`) and `TdLib`;
- the registry `DataStore<AccountRecords>`, the preferences `DataStore<Preferences>`, `AccountDirectories`, `DeviceEncryptionKey`;
- `Accounts`, `AccountRepository`, `AppClient`;
- app-wide localization and Coil's `MemoryCache`.

### 2.2 Account graph

The account graph is declared in `core:telegram:impl` and generated in `shared`. Metro's contributed graph extensions do exactly this: `shared` depends on every module that contributes to `AccountScope`, features included.

```kotlin
@GraphExtension(AccountScope::class)
interface AccountGraph : CloseableGraph, ViewModelGraph {
    val id: AccountRecordId
    val authorizationState: StateFlow<AuthorizationState?>
    val imageLoader: ImageLoader

    @OnGraphInit fun start(startup: AccountStartup) = startup.start()
    @OnGraphClose fun stop(shutdown: AccountShutdown) = shutdown.stop()

    @ContributesTo(AppScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        fun create(@Provides id: AccountRecordId, @Provides client: TdClient): AccountGraph
    }
}
```

- **Startup.** Metro runs callbacks in no particular order, so there is one init callback. `AccountStartup` runs its steps in a fixed order:
  1. the store subscribes;
  2. the followers subscribe;
  3. a launched coroutine sends the options and then `setTdlibParameters`.

  Everything subscribes before the first request reaches TDLib.
- **Shutdown.** `AccountShutdown` cancels the account's `CoroutineScope` and evicts the account's images. Closing TDLib is a suspend call, so `Accounts` does it before `close()`. That keeps every callback non-suspending, without Metro's experimental suspend providers.
- **Account scope.** The account's `CoroutineScope` is a `@SingleIn(AccountScope::class)` binding qualified with Metro's `@ForScope(AccountScope::class)`. Its job is a child `SupervisorJob` of the app scope's job, and it has the logging exception handler (§3.5).
- **Repositories:** `@Inject @SingleIn(AccountScope::class) @ContributesBinding(AccountScope::class) internal class DefaultXRepository(…) : XRepository`.
- **ViewModels:**
  - `@Inject @ViewModelKey(X::class) @ContributesIntoMap(AccountScope::class) class XViewModel(…)`;
  - with route arguments: `@AssistedInject`, plus an `@AssistedFactory @ManualViewModelAssistedFactoryKey @ContributesIntoMap(AccountScope::class)` factory, as the KotlinConf app's `SessionViewModel`.
- **Followers.** Today's `ManagedOperation`s become a `Set<AccountFollower>`, built with `@ContributesIntoSet(AccountScope::class)`. Their `subscribe()` only subscribes and sends no requests.
  - The followers are `ChatListFill`, `FileDownloads`, `GeneratedFiles`, `GeneratedPhotos`, `ManagedAccountTasks`, `ManagedContacts`, `ManagedForumTopics`, `ManagedLocalizationUpdates`, `ManagedNetworkType`, `ManagedProxySettings`, `ManagedWebProxyCarriers` and `SuggestedLanguagePack`.
  - `AccountLoggedOut` and `FutureLoginTokens` become fields of `AccountState`.
  - All of them react to TDLib's updates and none to the app's own actions (checked: every `actionsOf<T>` names an `Update`). So each one moves to `client.updatesOf<T>()` unchanged.
- **Option owners** are a `Set<TdlibOptions>`: `AccountPresenceManager`, `NotificationOptions`, `LocalizationOptions`.
- **Sign-in.** What lives in `UnauthorizedAccountScope` today moves into `AccountScope`: the sign-in repository, the auth ViewModels, `SuggestedLanguagePack`. A graph is the same whether or not the user has signed in yet.

What goes: `TdlibInstance`, every `koinScope`, `AppStorage`, `UnauthorizedAccountScope`, `closeAfterScreens`, `KoinGraphTest` (Metro checks the graph at compile time), Koin itself.

Metro details, checked in its sources:
- **ViewModels.** `ViewModelGraph` is an ordinary interface: `MetroViewModelMultibindings`, three `@Multibinds(allowEmpty = true)` maps keyed by class, plus `metroViewModelFactory`. So a graph extension can implement it, and contributions to `AccountScope` fill its maps.
- **Compose.** `LocalMetroViewModelFactory` is a `staticCompositionLocalOf`, and `metroViewModel()` reads it. Providing a factory per account's subtree works.
- **Internal implementations.** Implementations stay `internal` with the `generateContributionProviders` option (docs/aggregation.md).
- **Scopes.** `AccountScope` becomes a plain `object` in `core:telegram:api`, like KotlinConf's `object YearScope`. `AppScope` is Metro's own.
- **Platforms.** Aggregation across modules works on every target from Kotlin 2.3.20 (2.3.21 on JS); the project uses 2.5.0. The KotlinConf app runs Metro 1.6.1 with `metrox-viewmodel-compose` on wasmJs.
- **Callbacks** are kept non-suspending: suspend callbacks need Metro's opt-in suspend providers.

### 2.3 How a screen gets its account

```kotlin
@Composable
private fun AccountContent(account: AccountGraph) = key(account.id) {
    CompositionLocalProvider(
        LocalMetroViewModelFactory provides account.metroViewModelFactory,
        LocalImageLoader provides account.imageLoader,
    ) { AccountNavigation() }
}
```

- An entry calls `metroViewModel<X>()`, or `assistedMetroViewModel<X, X.Factory> { create(arg) }`.
- A ViewModel gets repositories through its constructor and nothing else.
- **Every ViewModel is account-scoped**, sign-in screens included, because a sign-in has its own graph too.
  - App objects such as `AccountRepository` reach ViewModels through the extension's inherited bindings: "a graph extension inherits its parent's bindings" (Metro's docs).
  - No app-level ViewModel exists today. The root reads `accounts.active` and has none.
- **The root takes its graph explicitly.** The platform entry point creates the `AppGraph` and calls `App(appGraph)`. What today's `App.kt` and `RootNavigation.kt` get from `koinInject` (localization, `SharedAccountContext`) becomes accessors passed down as parameters, not a `CompositionLocal`.
- Code in `shared` that isn't a screen (desktop notifications) reads typed accessors declared on `AccountGraph`.

## 3. Accounts

### 3.1 Registry

- The registry is the encrypted `DataStore<AccountRecords>`, in today's format.
- Writes are `updateData` with pure functions on `AccountRecords`: `signedIn(id)`, `loggedOut(id)`, `removed(id)`, `withSignIn(id)`. `AccountManager` and `AccountManagerModifier` go.

### 3.2 `Accounts`

`@Inject @SingleIn(AppScope::class) class Accounts(registry, tdLib, graphs: AccountGraph.Factory, directories, appScope)` takes over from `SharedAccountContext`, `TdlibInstances` and `ManagedCleanupAccounts`.

- **Reconcile.** One coroutine reconciles `registry.data` with the open graphs. It opens a graph for every record and for the sign-in id, and closes the graphs whose ids are gone (§3.4).
  - Its state, the followers and the closes run on `Dispatchers.Default.limitedParallelism(1)`. That is Kotlin's thread confinement, so it needs no Mutex.
  - It begins a sign-in when no account runs, but not before TDLib has reported `LoggingOut` or `Closed` for every record marked logged out. A mark TDLib contradicts must not put a sign-in over the account it hid.
- **Publish.** It publishes `StateFlow<ActiveAccounts>`: `primary` and `accounts` are `Account`s, each a graph and its user id, and `signIn` is a graph. This is internal. `Accounts` also implements `AccountRepository`, and `activeAccounts` maps the published value to the public `ActiveAccountsWithInfo`.
  - A user id is the graph's for its whole life: a TDLib instance never changes its user.
- **Follow.** It follows each graph's `authorizationState` and writes only the registry:
  - `Ready`: a sign-in → `signedIn`;
  - `Ready`: a record marked logged out → `stillSignedIn`, with a warning. TDLib is the truth; a stale mark once logged a valid session out (§13);
  - a login step for a record (logged out while the app wasn't running, or a refused key) → `removed`, and the graph is destroyed;
  - `LoggingOut` → `loggedOut`. Only TDLib's word marks a record;
  - `Closed` after `LoggingOut` → `removed`, with the log-out's login token. Then the graph closes and the directory is deleted.
  - The token is `options.authenticationToken` in the store. The store has applied it inline before the client reports `Closed`.
- **Commands.** `beginNewAuth`, `cancelNewAuth`, `restartAuth` and `switchToAccount` are registry transforms.
  - `logoutFromAccount` sends `LogOut` and returns once TDLib reports `LoggingOut`; the follower marks the record. TDLib's `log_out` stores the log-out and reports it at once, but answers only after the server.
- **Transforms.** They live in `extensions/AccountRecordsExt.kt`:
  - `withSignIn`, `withNewSignIn`, `withoutSignIn`, `withCurrent`;
  - `signedIn`, `alreadySignedIn`, `adopted`, `loggedOut`, `stillSignedIn`, `removed`, `withLoginToken`.
- **Push registration** becomes `DeviceTokenRegistration`, an app-scoped follower of `ActiveAccounts` and `PushTokenSource`.

### 3.3 Sign-in

- A sign-in is an ordinary `AccountGraph`. The shell picks its screens from `authorizationState`.
- Followers run in it too, as today. Today a sign-in instance already starts every `AccountScope` operation. A follower that sends requests waits for `AuthorizationStateReady`, as `ChatListFill` and `ManagedContacts` already do.
- On `Ready`, the registry promotes the same graph. The auth subtree leaves, and its ViewModels are cleared.
- If the user is already signed in on this device, the app switches to the existing account. The new client sends `LogOut`, as Telegram X does: `Destroy` would leave the new session alive on the server. Once TDLib reports `LoggingOut`, its record is written marked logged out; when TDLib closes, its graph closes and its directory is deleted.
- `cancelNewAuth` clears the sign-in id: the graph closes and its directory is deleted. `restartAuth` does the same, then sets a new id.
- A sign-in survives process death: the registry keeps its id, and TDLib keeps its state.
- `beginNewAuth` checks the account limit through `isPremium`, a `StateFlow<Boolean>` accessor on each graph.
- There is no second scope and no second store.

### 3.4 Close order

1. `Accounts` publishes `ActiveAccounts` without the account.
2. Compose disposes the `key(account.id)` subtree, and the entries' ViewModels are cleared.
3. `Accounts` calls `client.close()` unless TDLib is already closed, then `graph.close()`.

A closed Metro graph still serves requests (Metro's docs: "Post-close graph usage"), so a late read doesn't crash. By this order, though, nothing reads it.

- **Step 2 holds.** Nav3's `ViewModelStoreNavEntryDecorator` keeps entries' ViewModels in `rememberViewModelStoreProvider`. That provider is "automatically disposed of when the composable leaves the composition" and survives configuration changes (androidx `RememberViewModelStoreProvider.kt`). So the decorator must be remembered inside `key(account.id)`.
- **Quitting the app.** `Accounts.closeAll()`, called today from the desktop's shutdown hook (`StartKoin.kt:40`), closes every client and then every graph.
- **Switching the primary account.** This disposes only the old account's screens. Its graph stays open, and its followers keep running, for notifications.
- **A log-out under way is never cut short.** A graph that goes while TDLib is logging out gets no `Destroy`: TDLib destroys the files itself once the server has ended the session (`AuthManager::on_log_out_result`), and `Destroy` would leave the session alive there. Its directory is deleted after `Closed`.

### 3.5 Failures

- **`Closed` without a log-out.** This happens when the web worker dies, or `receive` fails and tdlib-kmp closes every client. `options.loggedOut` is false then. `Accounts` closes the graph and keeps the record, and the account reopens on the next start. Only `Closed` after `LoggingOut` removes the record and deletes the directory; a log-out mark alone never does.
- **Follower failures.** The account's `CoroutineScope` gets a `CoroutineExceptionHandler` (decided 2026-12-08):
  - in release builds it logs, and under the `SupervisorJob` one failing follower stops neither the others nor the app;
  - in debug builds it rethrows, so a failure isn't missed.
- **A damaged registry deleted every account.** This is today's behaviour, and §3.6 fixes it in KTG-13:
  - the registry's `ReplaceFileCorruptionHandler` returns an empty `AccountRecords()` (`AccountModule.kt:48`);
  - then at start `SharedAccountContext.kt:90` deletes every directory the registry doesn't name.

### 3.6 Registry recovery

**Rule.** An account's directory is deleted only after TDLib has opened it and reported that it isn't signed in, or after TDLib refused the device's key (as `TdlibInstances.open` does today, after Postbox). A registry that is missing, unreadable or out of date never deletes anything by itself. The directories on disk are the truth about which accounts exist. The registry adds only their order, the current account, log-out marks and login tokens, which is CLAUDE.md's "derive from TDLib states or files on disk".

**At start**, `Accounts` compares `directories.existing()` with the records and the sign-in id. Each directory the registry doesn't name is opened as a candidate graph. A candidate isn't published:
- **`Ready`**: the account is adopted. Its record is added after the known ones, and it becomes current if there was none.
- **Not signed in**: a sign-in that was interrupted, or what a log-out left. The graph closes and the directory is deleted.
- **TDLib refuses the key** (401 at `setTdlibParameters`): today's rule applies, and the data goes. A lost device key makes the data unreadable anyway.
- **Any other failure**: the directory stays on disk and the failure is logged.

**Writes** stay atomic. DataStore writes a temporary file and renames it, so a crash in the middle of a write leaves the previous registry. Recovery therefore loses only what the registry alone held: the accounts' order and the stored login tokens.

**How other clients do it:**

| Client | Account list | When the list can't be read |
|---|---|---|
| Telegram X (TDLib) | `tdlib_accounts.bin`; a directory is named by its slot (`tdlib`, `tdlib1`, …) | It recreates account 0, whose fixed directory still has its data, and deletes nothing (`TdlibManager.readAccountConfig`) |
| Unigram (TDLib) | No list: sessions are the numbered directories, and a session is signed in if its settings hold a `UserId` | Nothing to lose. It deletes unauthorized sessions only while an authorized one exists (`LifetimeService.GetSessionsToInitialize`) |
| plume (TDLib, Kotlin) | `accounts.json`, written through a temporary file and a rename | It keeps only the primary slot, whose paths are fixed. Its KDoc promises the other directories stay, but `removeOrphans` runs unconditionally and deletes them (`Accounts.kt:117`). That is the same bug as ours |
| Telegram iOS (not TDLib) | AccountManager's records | It deletes `account-*` directories missing from the records (`removeUnusedAccountDirectories`), which is where our cleanup came from |

Telegram X also has a recovery mode after a TDLib crash. Its instances wait until the user resolves the crash (`TdlibManager.inRecoveryMode`). That is out of scope here.

## 4. Store

```kotlin
@Inject @SingleIn(AccountScope::class)
class AccountClient(
    tdLib: TdLib,
    @ForScope(AccountScope::class) scope: CoroutineScope,
    private val store: Store,
) : SuspendTdClient(tdLib, Job(scope.coroutineContext[Job])) {
    override fun onUpdate(update: Update) {
        store.apply(update)
        if (update is UpdateAuthorizationState) authorizationState.value = update.authorizationState
        val _ = updates.tryEmit(update)
    }

    @Inject @SingleIn(AccountScope::class)
    class Store {
        val state: StateFlow<AccountState>
            field = MutableStateFlow(AccountState())

        fun apply(update: Update) {
            runCatching { state.update { reduce(it, update) } }
                .onFailure { Logger.e(it) { "${update::class.simpleName} wasn't applied" } }
        }

        fun update(transform: (AccountState) -> AccountState) = state.update(transform)
    }
}
```

Since tdlib-kmp `1.8.71-1.0.0-alpha05` (§13) the account's client is Kotogram's `AccountClient`, a `SuspendTdClient`: `onUpdate` runs on TdLib's thread, one update at a time in TDLib's order, as Telegram X's `Tdlib.ClientHolder.onResult` calls `processUpdate`. The store is nested in the client, as Telegram X nests `ClientHolder` in `Tdlib`, and both stay injectable on their own, so a class that only sends can't write the store. Before, the store collected `TdClient.updates` in `Dispatchers.Unconfined`.

- **Reducers.** `AccountState.reduce(update)` is a `when` that hands each update to its area. Each area keeps its own `when` in its own file, e.g. `PeersState.reduce(update: Update): PeersState`.
  - A `when` over classes is a chain of `is` checks, about 160 handled classes. That costs nanoseconds against today's 0.7 µs reduce. Step 2 measures it with the existing cost probe, on the JVM and on wasm.
- **Each field of `AccountState` has one kind:**
  - **pushed**: TDLib sends it as updates and expects the app to keep it; only reducers write it;
  - **requested**: TDLib only answers, so `cached` and commands write it;
  - **a loaded list** (§6).

  Mixed slices are split by field. In `privacy`, the rules are pushed (`updateUserPrivacySettingRules`), while the read-date and new-chat settings are requested. Step 2 classifies all 33 slices before it moves any write, and G3 follows from the kind.

  **Step 3 put the kind in the transform's name:**
  - `with…` writes a requested value from an answer. Examples: chat search, emoji statuses, privacy settings other than the rules, sessions, websites, available gifts, gift collections, installed backgrounds, story albums, owned bots, bot media previews, the application config, the premium state, message summaries.
  - `filling…` writes a pushed value only when it is absent: `fillingStory`, `fillingActiveStories`, `fillingGroupCall`, `fillingTopDonors`, `fillingPrivacyRules`, `fillingTonConnectSessions`, `fillingGiftAuction`, `fillingDownloads`.
  - `ListSlot` fields are loaded lists (§6.1).
  - Every other field is pushed, and only its reducer writes it.

  A script checked that no `with…` transform writes a field an update case also writes. The three that did became `filling…`.
- **Own writes** are named transforms of a slice, in the slice's reducer file next to the update cases they share helpers with. For example, `privacy.withSessions(sessions)` is applied as `store.update { it.copy(privacy = it.privacy.withSessions(sessions)) }` (step 3).
  - A slice that no update writes keeps its transforms in `extensions/XStateExt.kt` (only `ChatSearchStateExt.kt`).
- **Views:**
  - `view(read)`: `map` plus identity `distinctUntilChanged`;
  - `stateView(read)`: `stateIn(Eagerly)` for code that reads `.value`;
  - `cached(read, refresh)`: asks TDLib when the value is absent, then views it. It emits a `Loadable<T>` (`Loading`, `Loaded(value)`, `Failed(error, value?)`, in `core:telegram:api`), so a failed request reaches the screen. Today `refreshedView` drops the request's `Either`.
- **Going:**
  - `changes`, `StoreChange` and `actionsOf`;
  - `AccountAction` and its 105 types;
  - `Reducer`, `ReducerBuilder` and the route table;
  - `BufferedEvents`.
- **What stays:** `StoreState`, compared by identity.
- **Reacting to TDLib's events.** A follower collects `client.updatesOf<T>()`. Anything the user must see becomes state.
  - **Found in step 3:** tdlib-kmp's flows of one class don't keep TDLib's order across classes. A follower that needs it reads `client.updates` and filters: future login tokens before `Closed`, file generation's start and stop, the web proxy carrier's open, data and close, scheduled messages, and the history.
- **Where today's `bufferedEvents` users go:**
  - Call signalling data goes to the call engine's own follower, started with the graph, so nothing is lost. Today it can be dropped by a `Channel(64, DROP_OLDEST)`.
  - The speed-limit notice, a web app's sent message, story post results, paid reactions in group calls and TonConnect's disconnect requests become pending values in their slices. A screen shows one and acknowledges it.
    - Paid reactions keep only the latest 64 while no screen acknowledges them, as the old buffer did (my own limit).
    - Closing a web app acknowledges its sent message.

## 5. Order of updates and answers

- **G1.** One collector applies the updates, in TDLib's order.
- **G2.** When `send()` returns, every update TDLib sent before the answer is already in `state`. `AccountClient.onUpdate` applies an update on TdLib's thread before the next event is handled, and the answer's callback, which resumes `send`, comes after it (tdlib-kmp alpha05 `AbstractTdClient`, `TdReceiver.dispatch`).
- **G3, a rule.**
  - An answer never overwrites what an update carries.
  - If an answer fills a value that updates also set, it fills it only when the value is absent.
  - Values TDLib never pushes are the answers' to write.
- **Not used yet.** alpha05's protected callback `send` runs on TdLib's thread between the updates before and after the answer, so an answer could be written in order (tdlib-kmp#18). Commands still use the suspending `send`, which resumes the caller on its own dispatcher, so G3 stays.
- **Test.** `AccountClientOrderTest`: `FakeTdLib` sends updates and then an answer; when `send` returns, the state holds the updates.

The rules that keep G1–G3 true:

- **R1. Reducers are pure and cheap.** No I/O, no logging on the normal path, no sorting of a whole list.
  - They run on tdlib-kmp's receive loop, which serves every account of the process, and on wasm that is the UI thread.
  - `state.update` may run a reducer twice under contention.
  - Today a reduce costs about 0.7 µs.
- **R2. Only reducers write data that screens read and updates carry.** Followers cause side effects: requests, file generation, platform calls. A follower may keep private bookkeeping for its own work, such as `GeneratedFiles`' running generations. Data derived from updates moves into reducer cases:
  - `FileDownloads`' progress, from `updateFile`, becomes a `files` slice;
  - `SuggestedLanguagePack`'s id, from `updateOption`, already sits in `options`; the pack's info is a requested value;
  - `AccountLoggedOut` becomes `options.loggedOut`, set on `LoggingOut` inline, so the `StateFlow`'s conflation can't skip it;
  - `SelfUserOptions` goes, because `options.myUserId` exists.
- **R3. Nothing else collects `state` on `Unconfined`.** Otherwise it would run inside the receive loop.
- **R4. Exceptions.** A reducer's exception is caught per update and logged. Uncaught, it would end the collector, and under a `SupervisorJob` it would reach the default handler, which crashes on Android.
- **R5. Own writes are short transforms.** They run on the caller's thread, which may be Main.

## 6. Lists

### 6.1 Loaded lists in the state

```kotlin
data class LoadedList<out T>(
    val items: List<T> = [],
    val totalCount: Int? = null,
    val isComplete: Boolean = false,
    val isLoading: Boolean = false,
    val error: TelegramError? = null,
)

interface PagedContext<T, P> {
    val list: Flow<LoadedList<T>>
    val firstPage: Flow<P?>
    suspend fun loadMore(): Either<TelegramError, Unit>
    suspend fun refresh(): Either<TelegramError, Unit>
}
```

- **API (changed in step 4, my own design).** A repository returns a `PagedContext`, as iOS returns a context: `blockedMessageSendersContext(blockList)`. The draft's pair of functions per list would repeat up to seven parameters in 26 lists.
  - The context holds no resources and needs no `close`. Its viewers are the collectors of its flows.
  - `firstPage` is TDLib's first answer: a gift list's notification switch, a story list's pinned ids.
  - `error` is the last load's failure, as Paging's `LoadState.Error`. It is the only way the first page's failure reaches the screen. A later `loadMore` retries.
- **Where lists live.** In typed fields of their areas, e.g. `peers.blockedSenders: PersistentMap<BlockList, ListSlot<MessageSender, MessageSenders>>`, not in one untyped map. The map's key is the context's parameters (a data class in `store/` when there are several).
  - Updates edit lists in the reducer case that changes the same data, so the old value is at hand. For example, the case for `updateChatBlockList` moves the sender between block lists and knows the old list.
  - Own commands use named transforms of a slice, `extensions/XStateExt.kt`, applied with `store.update`: `peers.changingInviteLinks(chatId, links)`.
- **First page.** A viewer of a list with no first page loads it: a new list, or one a transform reset with `reloading()` when TDLib can't say what changed. For example, `setProfilePhoto` answers `Ok` without the photo.
- **Viewers and eviction** live in the slot, so a count and its drop are one CAS:
  - the flow's start adds a viewer;
  - its end removes one;
  - the last one out drops the slot, unless a page is on its way. That load drops it when it ends.

  A viewer that arrives during a drop gets the list or a fresh one, never a lost one (`DefaultPagedContextTest`).
- **The back stack.** The ViewModels' `WhileSubscribed(5_000)` keeps a list for 5 seconds after its screen stops, which covers rotation and short trips. A screen whose pages must survive a long trip collects with `Eagerly` in `viewModelScope`, so it views for as long as its entry lives.
- **One load at a time, without a lock.** `isLoading` is claimed by a CAS. A reset bumps the slot's `generation`, so a page asked for before the reset is dropped when it arrives.
- **Pages.** The next page starts at TDLib's offset: `offsetContext` uses `next_offset`, and `listContext` uses the items loaded (their count or the last one). An item a later page repeats is kept once.
  - A list is complete when TDLib returns an empty offset, or an empty page, or the total.
  - Each page's `totalCount` replaces the old one, so a count left unknown comes back.
- **Edits** (`extensions/LoadedListExt.kt`). Insert or replace by identity; place by order; remove.
  - `totalCount` changes only for a loaded item.
  - A removal of an item that isn't loaded makes `totalCount` unknown (`null`) until the next page, rather than guessing (`removing`).
  - Where the item is known to belong to the list, the count goes down anyway (`removingMember`, e.g. a block list, whose old value the update case knows). That fixes today's block list bug, where every `Removed` counted −1.
  - Where it may never have been in the list (a deleted message in the call list, a gift gone from a filtered list), only loaded items count (`removingLoaded`).
- **Followers of a list.** A list that asks TDLib again on an event follows `updatesOf` from its own flow, for as long as it is viewed. The star transactions refresh their head on `updateOwnedStarCount`.

### 6.2 Message history

`MessageHistory` is created by the screen with `viewModelScope`.
- It holds a window around an anchor, paged both ways and keyed by message id.
- Its edits come from `UpdateNewMessage`, `UpdateDeleteMessages` and the message changes. It subscribes before it asks for the first page.
  - One collector takes them all from `client.updates`. Separate `updatesOf` flows don't keep TDLib's order across classes, so a message's deletion could overtake its arrival (found in step 4).
- The chat stays open while the window lives (`OpenedChats`).

It follows Telegram X's `MessagesLoader`. The details are designed when the chat screen needs them; no screen uses a history today.

**Step 4 kept today's shape.** `MessageHistoryContext` is still created by the repository and closed by its owner. Its state is a `LoadedList<Message>`, newest first, with `hasEarlier` and `hasLater` beside it.
- **Not solved.** An update that TDLib sends after a page's answer can be applied before that page. A message deleted then comes back with the page, as before step 4. The chat screen's design adds tombstones for deleted ids.

### 6.3 Chat list

The chat list is already a slice. Its order becomes an incremental position index instead of a sort on every read: one chat moves, as in Telegram X's `TdlibChatList`. Today a sort on read costs 409 µs (3,000 chats) to 1,571 µs (10,000) per position change.

The index must also meet R1, because the reducer runs on the receive loop. The draft's candidates:
- **(a) A sorted array, copied with one entry moved.** No sort, no boxing, about n references per change.
- **(b) A persistent balanced tree.** O(log n) per change, but our own code: kotlinx.collections.immutable has no sorted collections.
- **(c) A sort on read over primitive arrays.** It keeps the reducer trivial.

**Measured in step 4** (JVM 25 on this Mac, random orders; the probe isn't kept):

| | a change, then a read: 3,000 / 10,000 chats | loading 3,000 / 10,000 chats one by one, one read at the end |
|---|---|---|
| today: a map, a boxed sort on read | 460–510 µs, 175 KB / 2.1 ms, 596 KB | 1–15 ms, 3.4 MB / 3.5–15 ms, 12 MB |
| (a) sorted arrays, one entry moved per change | 5–7 µs, 47 KB / 13–16 µs, 136 KB | 7–37 ms, 72 MB / 98–106 ms, 774 MB |
| (c) a map, a primitive sort on read | 320–335 µs, 48 KB / 1.1–1.3 ms, 157 KB | not measured |
| **(e) a map, and a read moves one chat in the last read's arrays** | 5–6 µs, 48 KB / 13–14 µs, 136 KB | 1–2.6 ms, 3.4 MB / 2.7–7.4 ms, 12 MB |

**Chosen: (e), my own variant.** (a) pays for every chat while a list loads: 774 MB of garbage for 10,000 chats.
- The reducer stays a map `put`, as today.
- A read after one change moves that chat in the arrays the last read built (`SortedChats.moving`). After several changes it sorts once.
- A load with a read every 50 chats costs 12–15 ms and 5–7 MB for 3,000 chats, against today's 17–22 ms and 8 MB.

`ChatListOrderTest` checks the order against a plain sort, with reads at random between changes.

## 7. UI layer

- **ViewModel state:** `val uiState = …map(::XUiState).stateIn(viewModelScope, WhileSubscribed(5_000), XUiState())`.
- **Commands** are functions that launch in `viewModelScope`.
- **Outcomes** are state: an error field the screen clears with `onErrorShown()`.
- **Orbit goes:** 12 `ContainerHost`s. They have one side effect, `PhoneScreenSideEffect.Submitted`, which becomes a field of the phone screen's state.
- **Adding an account.** The sign-in overlay works as today. `ActiveAccounts.signIn` is drawn over the primary account with its own `key` and its own ViewModel factory.
- **Navigation:**
  - each feature has `fun EntryProviderScope<NavKey>.xEntries(…)` and a `SerializersModule` for its keys;
  - `shared` lists them;
  - DI takes no part in navigation.

## 8. Modules

- `core:telegram:api` holds:
  - the repository interfaces and models, `TelegramError`, `LoadedList`, the public account models;
  - `object AccountScope`, a plain object that needs no DI library.

  Koin and Paginator leave its `api(…)` dependencies.
- `core:telegram:impl` holds the implementations, `AccountGraph`, `Accounts`, the store and the followers.
- **Features** hold the screens and the ViewModels contributed to `AccountScope`.
- `shared` holds the platform `AppGraph`s and the root navigation. The Android graph sits in `shared`'s androidMain, as the KotlinConf app does, and `android-app` only creates it.
- `core:navigation:{api,impl}` lose their Koin glue (`KoinNavigation.kt`, `extensions/ModuleExt.kt`).
  - Each feature gives a `SerializersModule` for its keys, and `shared` combines them where `PolymorphicSerializerConfig` does today.
  - `SharedViewModelStoreNavEntryDecorator` stays: it is about ViewModel stores, not DI.
- **The Metro plugin** is applied by the modules that inject: `core:telegram:impl`, `core:media`, `feature:*:impl`, `shared`. `generateContributionProviders` is set once in `gradle.properties` (spike finding S6).
- **Visibility (spike finding S1).** A class that other classes inject is public in `core:telegram:impl`, with its members `internal`. An implementation bound to a public interface stays `internal`.
- **Libraries.**
  - Removed: every `koin-*`, `kermit-koin`, `orbit-*` (with `orbit-test`) and `paginator-*`.
  - Added: Metro's plugin and runtime, `metrox-viewmodel` and `metrox-viewmodel-compose`.
- **Tests.** `KoinGraphTest` becomes `AppGraphTest` in `shared/jvmTest`. Metro already checks resolution at compile time. The test checks what compilation can't, on real TDLib as today:
  - an account graph opens, its followers subscribe before the first request, and it closes;
  - every ViewModel key resolves.

## 9. Kept

- `TelegramError` with `Either` for commands;
- `AccountRecords` and its format;
- `AccountDirectories`, `DeviceEncryptionKey`;
- the `TdlibOptions` owners;
- `OpenedChats`, `ChatListFill`;
- one Coil `ImageLoader` per account;
- `StoreState`;
- kotlinx.collections.immutable, DataStore, Kermit, Nav3.

## 10. Migration (KTG-13)

0. **Spike: Metro.** It goes on a branch and is kept only if it passes. Otherwise use one Koin scope per client, as documented. It passes when:
   - the app graph, the account graph and the chat list screen build on all four targets with the project's KEEP flags;
   - two accounts each get their own graph, and a graph closes;
   - a plain and an assisted ViewModel come from the account's factory in a Nav3 entry;
   - an account ViewModel injects an app object (`AccountRepository`) through the inherited bindings;
   - `internal` implementations compile with `generateContributionProviders`;
   - Android Studio shows no false errors. Its bundled compiler (2.5.0-dev-7307) is listed in Metro's compatibility table only up to Metro 1.5.2;
   - the build time on four targets is noted.

   **Result (2026-12-08, branch `refactoring/KTG-13-architecture`): passed, apart from two checks left to the developer.**
   - **What runs through Metro.**
     - `AppGraph` is in `shared`.
     - `AccountGraph`, a contributed extension, is declared in `core:telegram:impl` and created for every TDLib instance next to its Koin scope. It is closed with that scope.
     - Six internal repositories are behind the chat list.
     - `ChatListViewModel` is a plain ViewModel and `ChatViewModel` an assisted one. Their entries call `metroViewModel()` and `assistedMetroViewModel()`. `RootNavigation` provides `LocalMetroViewModelFactory` per account.
     - Koin still owns the client and the store, bridged by `KoinAccountBindings`.
   - **Builds (no baseline without Metro was taken):**

     | Target | Task | Time |
     |---|---|---|
     | JVM | `KoinGraphTest` on real TDLib | 30 s incremental, 177 s cold with configuration |
     | wasm | compile | 68 s |
     | wasm | development executable | 68 s |
     | iOS | compile | 65 s |
     | iOS | debug framework for the simulator | 344 s |
     | Android | compile | 73 s |

     spotless and detekt are clean.
   - **`KoinGraphTest`** creates two account graphs for one instance and builds `ChatListViewModel` through Metro with its six repositories. It creates the assisted factory, closes the first graph, and checks that the second still serves.
   - **Left to the developer:**
     - Android Studio's view of the Metro code, after a Gradle sync;
     - the chat list and a chat in the running app with real accounts.

     The inherited-binding check waits for step 1: no app object is bound in `AppGraph` yet.

   **Findings that change the design:**
   - **S1. Metro obeys Kotlin's `internal`.** Its FAQ: "Metro is an all-Kotlin system … it fully understands the Kotlin language's visibility system and must also abide by it". With `generateContributionProviders`, an `internal` implementation bound to a public type works across modules (the six repositories and the ViewModels prove it), but only if its constructor's parameter types are public.
     - So a class that others inject is public in `core:telegram:impl`, and its members stay `internal`. `AccountStore` became `class AccountStore` with internal `state`, `changes`, `dispatch`, `actionsOf` and `reduce`.
     - Only `shared` sees `impl`, so features still see nothing.
   - **S2.** `@ContributesIntoMap` needs `binding = binding<ViewModel>()` while a ViewModel has a second supertype. Today that is Orbit's `ContainerHost`; the binding goes with Orbit in step 6.
   - **S3.** Metro 1.6.1 marks `CloseableGraph`, `@OnGraphInit` and `@OnGraphClose` `@ExperimentalMetroApi`, so `AccountGraph` opts in at file level. The risk is that the lifecycle API changes.
   - **S4.** metrox needs the app's own `MetroViewModelFactory` subclass, bound in the account scope (`AccountViewModelFactory`, as metrox's KDoc recommends).
   - **S5.** Koin and Metro can run side by side through a bridge. So step 1 can move class by class, and the app works after every commit.
   - **S6.** `generateContributionProviders` is a Gradle property (`metro.generateContributionProviders=true` in `gradle.properties`), so the convention plugin needs no Metro code.
The spike decides the DI, and step 1 moves to Metro at once (decided 2026-12-08). It folds the sign-in scope and `TdlibInstance` into the move rather than porting them. After each step every target builds and the tests are green. Sizes are rough: S, M, L.

1. **DI: Koin to Metro (L).** If the spike failed, the same step runs inside Koin, with one scope per client. It covers:
   - the platform `AppGraph`s and the `AccountGraph` extension;
   - constructor injection, so `TdlibInstance`, `AppStorage` and every `koinScope.get` go (about 60 files);
   - one graph per client, so sign-in moves into `AccountScope` and the second `AccountStore` and `UnauthorizedAccountScope` go;
   - `closeAfterScreens` goes, because a closed Metro graph still serves late reads (§3.4);
   - ViewModels through metrox, entry functions as in NiA, the features' `SerializersModule`s;
   - the convention plugin's options and `AppGraphTest`.

   Tests: `AppGraphTest`, and the desktop app through start, switching and adding an account.
2. **Order and bugs (S).**
   - The `Unconfined` collector and the G2 test.
   - Stop restating privacy rules after a set, and fix the block list's count.
   - The account scope's exception handler.

   Tests: G2, a reducer that throws.
3. **Store API (L).** `store/` is 97 files and 2,609 lines; `dispatch` has 118 call sites.
   - Classify the 33 slices.
   - Delete `changes`, `actionsOf`, the actions and `BufferedEvents`.
   - Reducers become `when`; own writes become transforms; add `cached` and `Loadable`.
   - Followers move to `updatesOf`; `files` and `loggedOut` move into the state.
   - Measure the `when` dispatch on the JVM and on wasm.

   Tests: reducers per area, `cached`, G3 fills.
4. **Lists (M).** 31 sites in 16 repositories; no screen uses them yet.
   - `LoadedList` slices with viewers and claims.
   - Delete `paging/` and Paginator.
   - Choose the chat list's order by measurement.

   Tests: a drop racing a new viewer, concurrent `loadMore`s, `totalCount` on removals.
5. **Accounts (L).**
   - `Accounts` replaces `SharedAccountContext`, `TdlibInstances`, `ManagedCleanupAccounts` and `AccountManager`.
   - The close order (§3.4), the failures (§3.5) and registry recovery (§3.6).

   Tests with `FakeTdLib`:
   - open, close, promotion, cancel, an existing user, `Closed` without a log-out;
   - a registry replaced by the corruption handler, with two signed-in directories and one interrupted sign-in on disk: two are adopted and one is deleted;
   - an unknown directory whose key TDLib refuses.
6. **UI (M).** Orbit becomes `stateIn` in 12 ViewModels; the phone screen's side effect becomes state.
7. **Docs (S).** CLAUDE.md (the Store, DI, Repositories and Layout rules), architecture.md, telegram-core.md, multiaccount.md and the handoff, with tdlib-kmp#18–#20.

Steps 1, 2 and 5 also run the desktop app (`run-desktop`) through start, switching and adding an account, without signing in.

**Risks:**
- Metro in the IDE (step 0).
- G2 rests on tdlib-kmp's internals; the G2 test guards it until #18 is answered.
- The reducer's cost on wasm (step 3).
- The chat list's order (step 4).
- Registry recovery opens unknown directories at start, so step 5's tests cover every outcome in §3.6.

## 11. Open questions

None. The developer decided all three on 2026-12-08:

1. **A damaged registry.** Fix it in KTG-13, after looking at how other TDLib clients recover. That is §3.6.
2. **Step order.** Move to Metro right after the spike: "we lose nothing". So §10's step 1 folds the sign-in scope and `TdlibInstance` into the move, instead of porting them.
3. **The account scope's exception handler.** It logs in release and rethrows in debug (§3.5).

## 12. Review log

Ten passes over the draft. Each checks it against one question, against the code or the sources, and records what changed.

1. **Does every current responsibility have a place?** The checks:
   - the 17 `ManagedOperation` bindings, the 4 `UnauthorizedAccountScope` modules, every `actionsOf`, `store.changes` and `bufferedEvents` user, the `TdlibOptions` owners, and the runtime lookups in `shared` (`StartKoin`, `RootNavigation`, `KoinGraphTest`);
   - only the history context and the paged contexts follow the app's own actions, and §6 replaces both.

   Added: the follower list, where the sign-in scope's members go, and where `bufferedEvents` users go.
2. **Lifetimes and sign-in.**
   - Following a graph through sign-in, promotion, cancel, restart, an existing user, log-out, quit and process death left gaps. Added: cancel and restart, `Destroy` for an existing user, `closeAll`, and `isPremium` for the account limit.
   - Checked that followers wait for `Ready`, so they can run in a sign-in graph.
   - Checked that leaving composition clears ViewModels (androidx `RememberViewModelStoreProvider`). The decorator has to sit inside the account's `key`, so it doesn't outlive the account.
3. **Order and concurrency.**
   - Traced G2 through tdlib-kmp:
     - the loop is sequential;
     - `deliver`'s `withLock` may suspend, but the next event waits;
     - an unconfined collector runs inside `tryEmit`;
     - per-class flows are emitted after the store's, also inline.
   - Found that the draft let a reducer's exception end the collector, and on Android crash the app. Fixed in the sketch.
   - Added rules R1–R5: purity and cost, a single writer of pushed data, no other unconfined collectors, exceptions, short own writes.
4. **Can Metro do it?**
   - Checked in Metro's sources and docs:
     - `ViewModelGraph` and `LocalMetroViewModelFactory`;
     - contributed graph extensions and how their factories are injected (KotlinConf's `ConferenceService`);
     - `generateContributionProviders` for `internal` classes;
     - targets and Kotlin versions;
     - callbacks run in no order, and suspend callbacks need an opt-in;
     - a closed graph still serves requests.
   - Found two risks for the spike: IDE support in Android Studio Stingray, and whether app-level ViewModels resolve inside an account's subtree.
   - Callbacks became non-suspending, and `Accounts` closes TDLib before `close()`.
5. **The state model.**
   - Five followers keep their own `MutableStateFlow`s, and `ManagedForumTopics` writes answers into the store.
   - R2 was too strict for file generation's bookkeeping, so it now separates data screens read from private work.
   - `files`, `options.loggedOut` and the suggested pack move into the state; `SelfUserOptions` goes.
   - Every field gets one kind, pushed, requested or list, so that G3 can be checked per field.
   - The cost of `when` dispatch is to be measured in step 2.
6. **Lists.** The draft had three gaps, now closed:
   - **Eviction.** A viewer counter outside the state could drop a list a new viewer just took. Counts now live in the state, and a count and its drop are one CAS.
   - **Concurrent loads.** Two `loadMore` calls could load the same page. A CAS claim on `isLoading` stops that, without a lock.
   - **Counts.** `totalCount` on removals of items that aren't loaded is now unknown rather than guessed, which also explains today's block list bug.

   The chat list's order lists three candidates that also satisfy R1, to be decided by measuring.
7. **The UI layer.**
   - Read the root:
     - the root has no ViewModel; it injects `SharedAccountContext` and localization through `koinInject`;
     - the sign-in screens draw over the primary account;
     - Orbit has one side effect in the whole app.
   - Every ViewModel can be account-scoped, so the spike's check on app-level ViewModels was replaced by one on inherited bindings, which Metro documents.
   - The root now takes `AppGraph` as a parameter.
8. **Modules and build.**
   - Listed every Koin, Orbit and Paginator dependency: ten modules.
   - Added where the Metro plugin goes and how the convention plugin configures it.
   - Added what leaves `core:navigation`, with `SharedViewModelStoreNavEntryDecorator` kept.
   - Added the library diff and the runtime test that replaces `KoinGraphTest`.
9. **Failures.**
   - Traced start-up cleanup: a registry the corruption handler replaced makes `SharedAccountContext.kt:90` delete every account directory. This is existing behaviour; added §3.5 and open question 1.
   - Added three rules:
     - `Closed` without `LoggingOut` keeps the account;
     - a logging exception handler on the account scope;
     - `cached` emits `Loadable`, so errors reach screens.
10. **Migration and tests.**
    - The first order ported the sign-in scope and `TdlibInstance` to Metro only to delete them later. Simplification now comes first, in Koin, and Metro comes second.
    - Constructor injection got its own mechanical step.
    - Every step names its tests and a rough size.
    - The desktop app is checked through start, switching and adding an account.
    - The risks are listed in one place.

**After the review (2026-12-08).** The developer answered the three open questions:
- **Step order.** Metro comes right after the spike, so step 1 now folds the sign-in scope and `TdlibInstance` into the move. This replaces pass 10's order.
- **Registry recovery** (§3.6) was added after reading how Telegram X, Unigram, plume and Telegram iOS handle a list they can't read. Only Telegram X and Unigram never lose an account's data to it. plume claims it doesn't, but its code does.
- **The exception handler** logs in release and rethrows in debug.

## 13. Progress

**Step 1 (DI to Metro): done, `47ba269`.** The spike is commit `f33822f`.

The whole of DI moves at once, in phases that compile alone: impl → its tests → media and features → shared and the apps. One commit lands at the end, once everything is green.

A bridge in both directions would have cost more than the move itself: app singletons and account classes depend on each other.

- [x] Metro annotations on the 108 definitions Koin built from a constructor reference (`scratchpad/metro/annotate.py`). Classes injected by type became public (S1).
- [x] `TdlibInstance` goes: classes take `TdClient`, `@ForScope(AccountScope::class) CoroutineScope`, `AccountRecordId`; `ManagedOperation.start()` takes nothing.
- [x] Platform functions: the Koin `Scope` receiver becomes a `PlatformContext` parameter, an expect class as in Coil (Android: `Context`). The few `get()` inside actuals become parameters.
- [x] Koin's lambda definitions become `@Provides` in binding containers, one per old module. App singletons take `@ForScope(AppScope::class)`.
- [x] Sign-in folds into the account graph. `SuggestedLocalizationRepository`'s two implementations merge, with the filter chosen by authorization. `GeneratedPhotos` and `GeneratedFiles` filter by their own prefixes, so they can run together.
- [x] `TdlibInstances`, `SharedAccountContext`, `ManagedCleanupAccounts`, `Account` and `UnauthorizedAccount` hold graphs. `AccountGraph` gets accessors and its own scope, cancelled `@OnGraphClose`.
- [x] Delete the Koin modules, `AppStorage`, `TdlibInstance`, `UnauthorizedAccountScope` and the Koin `AccountScope`.
- [x] core:telegram:impl compiles for the JVM. About twenty internal types became public, each one some public signature exposed (`scratchpad/metro/expose.py`).
- [x] media: `AccountImageLoader` in the account scope; the shell reads it through a contributed interface (`asContribution`).
- [x] features: entry functions after NiA, a `SerializersModule` per feature, the destinations listed explicitly in `shared`.
- [x] shared: an `AppGraph` per platform (Android's takes `Context`), the root wired explicitly, the platform background and notification classes.
**What the move to Metro taught, beyond the spike:**
- **M1. `asContribution` only works on a root `@DependencyGraph`, not on an extension such as `AccountGraph`.**
  - Types `core:telegram:api` has (notification and peer repositories) are accessors on `AccountGraph`.
  - The shell's account chrome (the image loader, the navigation destinations) comes through `AccountShellViewModel`, injected per account. Its store is `rememberViewModelStoreOwner()` inside the account's `key`.
  - Only impl's tests cast the graph to a test interface (`TestAccountGraph`).
- **M2. `@ExposeImplBinding`** is needed on a contributed class that is also injected by its own type, for example `AccountStore`, `SharedAccountContext` and the followers others read.
- **M3. ViewModels that take a `SavedStateHandle`** are metrox's assisted ViewModels: a `ViewModelAssistedFactory` builds them from `CreationExtras.createSavedStateHandle()`. `AccountViewModelFactory` serves all three of metrox's maps.
- **M4. `createGraphFactory` is an intrinsic that Metro's compiler replaces.** So the apps call `createAppGraph`, written in `shared`, which applies Metro. `shared` exports `core:telegram:impl` and Metro's runtime as `api`, because the apps compile against the graphs' supertypes, as Koin was exported before.
- **M5. Startup that Koin's `createdAtStart` gave** is now contributed `@OnGraphInit` callbacks: `TelegramStartup` in impl, and one in each platform's `AppGraph` for its background work or notifications.
- **M6. What tests replace is grouped in containers they can exclude:**
  - `EnvironmentBindings`: data directory, initialization arguments, network types;
  - `StorageBindings`: registry, preferences, cipher;
  - `TdLibBindings`.
- **M7. Android components the system creates** (workers, a receiver, a job service) read the graph through `AppGraphOwner`, which the `Application` implements.
- [x] tests:
  - a Metro test graph in impl's jvmTest replaces `TelegramTestRuntime`'s Koin;
  - `koinScope.get<X>()` becomes accessors on a test-only contributed interface;
  - `KoinGraphTest` becomes `AppGraphTest`.
- [x] every target, lint, the desktop app. Committed as `47ba269`.

**Step 2 (order): done.** The update collector is inline (G2 test green), privacy rules are no longer restated after a set (the fake now sends TDLib's update first), and the account scope logs failures and rethrows when `ApplicationBindings.isDebuggable`. The block list count moves to step 4: the Paginator context can't tell an unloaded member from a stranger, and it goes in that step anyway. Steps 3 and 4 run together, lists first, because the contexts follow `store.changes`.

**Step 3, first part (reducers): done, `aa7c519`.** Each area's reducer is `AccountState.reduceX(action)` with a `when`, and the store folds the 32 in their old order. Redux Toolkit's builder and the route table are gone.

**Step 4 (lists): done.** 26 contexts in 16 repositories and the history moved off Paginator. §6.1 and §6.2 describe what was built.
- Paginator and `paging/`'s Paginator classes are gone. `paging/` now holds `DefaultPagedContext` over a `ListSlot`.
- Eleven actions that only lists read are gone, replaced by transforms: `BlockListChanged`, `ProfilePhotosAction`, `CallMessagesDeleted`, `AffiliateProgramsAction`, `GiftsAction`, `StarSubscriptionEdited`, `ChatMemberChanged`, `InviteLinksAction`, `TonWalletTransferSent`, `ChatThemeSet`, `StoryListsAction.Pinned`.
- The old `PagedList` (similar chats, active stories) became `LoadedList`, so the API has one list type.
- Tests: `LoadedListExtTest` (counts on removals), `DefaultPagedContextTest` (a drop racing a new viewer, sixteen loads at once asking once), and the 14 repository tests through a test view (`ViewedContext`).
- The chat list's order is (e) in §6.3, chosen by measurement: as fast as an index for one change, as cheap as today on a load.

**Step 3, second part (no action log): done.**
- The 70 own actions became named transforms in their slices' reducer files, by script (`scratchpad/metro/actions_to_transforms.py`), and the 80 `dispatch` calls became `store.update`.
- `changes`, `StoreChange`, `actionsOf`, `dispatch`, `AccountAction` and `BufferedEvents` are gone. The store only folds TDLib's updates, and the reducers take `Update`.
- Eleven followers moved to `updatesOf`, or to `client.updates` where they need TDLib's order across classes.
- `AccountLoggedOut` and `SuggestedLanguagePack` became `options.loggedOut` and `options.suggestedLanguagePackId` (R2).
- The chat search slice has no update case left, so its reducer is gone.
- **`cached` and `Loadable`: done.** `askedView` and `refreshedView` are one `cached(read, asksAgain) { ask }`. 38 repository functions now return `Flow<Loadable<T>>`: `Loading`, `Loaded`, or `Failed(error, value?)` with what was there before.
  - The UI reads `.value`. Notifications wait for the first answer: `first { it !is Loadable.Loading }`.
  - `FakeTdLib` answers `getChat` and `getUser` for unknown peers with TDLib's errors, not `Ok`.
- **G3 fills: done.** Three answers wrote values updates also carry: privacy rules, TonConnect sessions and a gift auction's state. They are now `filling…` transforms, and those values are no longer asked again on every view. The other answers write requested values only.
- **`files` slice: done.** The download manager's paused files and counts are written by `FilesReducer`; `FileDownloads` views them and fills them from `searchFileDownloads` at start.
- **The cost of the fold, measured** (JVM 25, this Mac, the research's method; the probe isn't kept):

  | An update | 10,000 users, 3,000 chats | 50,000 users, 10,000 chats |
  |---|---|---|
  | the mix, through the 31 reducers' `when`s | 1.4–2.2 µs, 1.6 KB | 1.7–2.0 µs, 1.7 KB |
  | a user's status alone | 0.9–1.1 µs, 0.95 KB | 1.1–1.2 µs, 1.1 KB |
  | the route table before step 3, from §3 of the research | 0.71 µs, 1.6 KB | 0.67 µs, 1.6 KB |

  - The fold is 2–3 times the old route table: every update visits all 31 reducers, about 160 `is` checks. Decoding the update from JSON costs about 1.2 µs, so the reducer is now about as much again.
  - The draft's single `when` that hands each update only to its areas would win this back. It needs every case in two places, so it waits for a measurement on wasm or a phone that shows a problem. Not measured on wasm: the module has no wasm tests.
  - `isMessageChange` is now a `when` of `is` checks instead of a `KClass` lookup. It made no measurable difference, but needs no reflection.

**Step 5, first part (registry recovery, §3.6): done.**
- `UnusedAccountDirectories` became `AccountRecovery`. It no longer deletes the directories the registry doesn't name.
  - Each one is opened as a candidate graph through `TdlibInstances` and waited for, up to 30 s.
  - A signed-in candidate is adopted: its record goes after the known ones, and it becomes current if there was none. Its open graph is the one the account then uses.
  - A candidate at a login step, or one that finishes a log-out, is destroyed and deleted.
  - A refused key starts the database over, so that candidate is at a login step and goes as well.
  - Any other failure keeps the files and logs.
- Recovery runs before the first reconcile, so an empty registry doesn't start a sign-in over adopted accounts.
- Tests: two signed-in directories and an interrupted sign-in under an empty registry, a refused key, a directory TDLib can't open.
- The developer then chose to do the structural part in KTG-13 as well.

**Step 5, second part (`Accounts`): done.** `SharedAccountContext`, `TdlibInstances`, `ManagedCleanupAccounts`, `AccountManager`, `AccountManagerModifier`, `UnauthorizedAccount` and `FutureLoginTokens` are gone.
- **`Accounts`** reconciles the registry with the open graphs, publishes `ActiveAccounts`, follows each graph and closes it in §3.4's order. It also implements `AccountRepository`: a separate facade would only delegate.
- **Confinement, not a coroutine-local map.** Its state is shared by the reconcile coroutine, one follower per graph and the closes, so all of them run on `Dispatchers.Default.limitedParallelism(1)`. That is Kotlin's thread confinement. `closeAll` runs there too, so it sees every open or closing graph.
- **The registry** is `DataStore<AccountRecords>` with the pure transforms of §3.2, tested in `AccountRecordsExtTest`.
- **Startup is the graph's.** `@OnGraphInit` runs `AccountStartup`, which Metro calls inside `AccountGraph.Factory.create`:
  - the store takes updates from `AccountClient.onUpdate`, so it subscribes to nothing (since alpha05; before, it subscribed first);
  - then the followers subscribe;
  - then a coroutine sends the options and `AccountDatabase` sends `setTdlibParameters`, with the device key and Postbox's rule for a refused key.
  - `AppGraphTest` on real TDLib proves that `@OnGraphInit` runs for a graph extension.
- **The login token** is `options.authenticationToken`, read when the client reports `Closed` and stored with the removal. So `FutureLoginTokens` and its `awaitClosed` workaround are gone.
- **`AccountRecovery`** stays its own class. It opens candidates through the factory and returns the adopted graphs, and `Accounts` follows those graphs.
- **Departures from §3, decided while writing:**
  - **An existing user's new session sends `LogOut`, not `Destroy`** (§3.3, corrected there). `Destroy` would leave the session alive on the server; Telegram X and the previous code log it out.
  - **`Account` stays a small class**, a graph and its user id. The draft published bare graphs, but the shell and notifications need the user id, and it never changes for a graph.
  - **`ManagedOperation` keeps its name.** §2.2 renames it `AccountFollower`; that is cosmetic and left out.
- **Tests:**
  - `AccountsTest`, 25 cases. New ones: a finished sign-in keeps its graph, switching, `Closed` without a log-out keeps the record and files, a restarted sign-in destroys the old one.
  - The checks that files were deleted now write a database file first. The fake TDLib creates no directories, so before this those checks passed whatever happened.
  - `AccountsTest` and the network and notification tests passed three runs in a row.

**After the developer's run on their own data (2026-12-08).**
- **The log-out follows TDLib** (the developer's call). An account was logged out 110 ms after start.
  - Its record carried a `LoggedOut` mark from a build before KTG-11's close fix (`e62c0d5`), and `Accounts` finished the log-out the mark asked for.
  - TDLib logged "Logging out by user request", which only a client's `logOut` produces (`AuthManager::log_out`).
- **Now:**
  - a record is marked only when TDLib reports `LoggingOut`; `logoutFromAccount` and an existing user's new session send `LogOut` first and wait for that;
  - a mark TDLib contradicts with `Ready` is dropped (`stillSignedIn`), and the account stays;
  - `Closed` removes a record only after `LoggingOut` (`options.loggedOut`); a login step removes it at once;
  - a graph that goes while TDLib is logging out gets no `Destroy` (§3.4).
  - Tests: three new cases in `AccountsTest`, each failing on the previous code; `stillSignedIn` has its own.
- **Compottie crashed the chat list after a fresh sign-in** (`5de8adf`).
  - It parses an animation on its IO dispatcher, then hands it out of its cache synchronously, so a composition whose snapshot came first read state made after it.
  - `LottieImage` now passes `SnapshotLottieCache`, which publishes animations in a `SnapshotStateMap`. Compottie 2.4.0 has the same code.

**Step 6 (UI): done.** Orbit is gone from the catalog, the builds and the 12 ViewModels.
- **Auth screens (9).** Commands and TDLib's authorization state both write the state, so it is a `StateFlow` with an explicit backing field. The work Orbit started on create runs in `init`.
  - Commands are functions that launch in `viewModelScope`.
  - A converter did the mechanical part: `reduce` → `state.update`, `intent` → `viewModelScope.launch` (`scratchpad/metro/orbit_to_statein.py`).
- **Chat screens (3)** followed TDLib only while subscribed (`repeatOnSubscription`). Each is now `stateIn(viewModelScope, WhileSubscribed(5_000), …)`.
  - The chat screen maps its peer.
  - Search and the list keep a private screen state that their commands write, and a `channelFlow` follows the repositories while it is collected.
- **The phone screen's only side effect** became state, `isSubmitted`, which the screen acknowledges with `onSubmitShown()` after calling `onSubmit` (§7).
- **Screens** collect with `collectAsStateWithLifecycle()`.
- **Tests** set a test `Main` dispatcher on `runTest`'s scheduler and read `state.value`, instead of orbit-test.
- **ViewModel bindings.** With Orbit's second supertype gone, `@ContributesIntoMap` no longer needs `binding<ViewModel>()` (S2).

**tdlib-kmp `1.8.71-1.0.0-alpha05` (2026-12-09, the developer's call: an own `SuspendTdClient`).**
- **What alpha05 changed** (tag `v1.8.71-1.0.0-alpha05`):
  - `TdClient.create(tdLib, scope)` returns at once. The client lives in the scope: cancelling it closes the instance.
  - `AbstractTdClient` and `SuspendTdClient`: `onUpdate` and the callbacks of the protected `send` run on TdLib's thread, one at a time in TDLib's order (#18).
  - The receive loop runs on a thread of its own (#19), and `TdClient.updates` replays up to 1000 updates to its first collector (#20).
  - `updatesOf` is an extension, `updates.filterIsInstance<T>()`: alpha04's flow per class is gone.
  - The generator reads td_api.tl's "may be null", "pass null" and "must be null" in objects too. 77 fields of input objects became nullable. A "may be null" vector now has nullable elements: `Messages.messages` is `List<Message?>`.
  - td_api.tl's bots-only and test-only declarations carry `@TdBotsOnly` and `@TdTestOnly`, opt-ins that warn.
- **`AccountClient`** (`store/AccountClient.kt`) is the account's `SuspendTdClient`, with the store nested in it as `AccountClient.Store` (the developer's call: one entry, as Telegram X's `Tdlib`; the store's file is in `store` beside its reducers).
  - `onUpdate` applies the update to the store, then sets `authorizationState`, then emits to `updates` for followers. Telegram X does the same: `Tdlib.ClientHolder.onResult` calls `processUpdate` on TDLib's thread.
  - `TdClient` is final, so `AccountClient` keeps its own `updates` (no replay: the followers subscribe before the first request) and `authorizationState`. `updatesOf` is in `AccountClientExt.kt`.
  - The graph makes the client in the account's scope, so `AccountGraph.Factory.create` takes only the id. A graph closed before its instance (`AccountRecovery`'s unopened directory) now closes the instance too.
  - `AccountStore` became `AccountClient.Store`. It doesn't know the client; `start()` and the `Unconfined` collector are gone. The extensions are `AccountClientExt.kt` and `AccountClientStoreExt.kt`.
  - `AccountStoreOrderTest` became `AccountClientOrderTest`.
- **#14's workaround is gone:** `setAuthenticationPhoneNumber` sends `PhoneNumberAuthenticationSettings` with missed calls and the stored login tokens, as Telegram X (`Tdlib.java:6061-6080`; research [08-auth.md](../research/core-telegram/08-auth.md) §10). Flash calls, the SIM flags and SMS Retriever stay off; Firebase is for official apps only.
- **Bytes compare by content now,** so `FakeTdLib.resultsByClass` is gone and the two tests that needed it answer their request itself.

**Platform bindings in the graph (2026-12-09, the developer's picks).** Before, 20 `expect` functions in impl, one in auth and a flag in media fed common `@Provides`, and an own `PlatformContext` carried Android's `Context` into them.
- **Source:** Metro's [multiplatform docs](https://github.com/ZacSweers/metro/blob/main/docs/multiplatform.md): a graph in `commonMain` can't see platform contributions, so the graph is in the platform source set (ours are, in `shared`). The KotlinConf app does the rest this way: an `AndroidBindings`/`IosBindings`/`JvmBindings`/`WebBindings` container per platform, `@ContributesBinding` on its own platform classes (`OkioAssetStorage` in `nonWebMain`), `expect`/`actual` only for small functions outside the graph.
- **Containers, one per platform** (the developer's pick): `{Platform}TelegramBindings` and `NonWebTelegramBindings` in impl, `{Platform}AuthBindings`, `{Platform}MediaBindings`. `{Platform}EnvironmentBindings` (data directory, `InitializationArguments`, `Flow<NetworkType>`) is split off because the test graphs replace exactly it, as they excluded `EnvironmentBindings` before.
- **Own classes are contributed:** the storage ciphers, the device keys, the account directories, transliteration and word tokenizers, input files. `DefaultFileRepository` is the `FileRepository` everywhere but the web, where `WebFileRepository` wraps it with `priority` (Metro's `@ContributesBinding.priority`; the wrapped class keeps its own binding).
- **Optional:** `PlatformLanguage?` comes from Android (API 33+) and iOS; JVM and web give none, and `DefaultLocalizationRepository` takes `= null` (Metro's optional bindings).
- **Former utilities:**
  - `platformDataStore`/`platformPreferencesDataStore` are `DataStoreFiles` (my own interface), `OkioDataStoreFiles` in `nonWebMain` and `OpfsDataStoreFiles` on the web;
  - `systemFileSystem` is a `FileSystem` binding per platform;
  - `secureRandomBytes` is KotlinCrypto's `CryptoRand` (`org.kotlincrypto.random:crypto-rand` 0.6.0, the developer's pick);
  - `platformSupportsProxies` and the secure storage's location are qualified bindings (`@ProxiesSupported`, `@SecureStorageLocation`);
  - the web's TDLib worker is a `Worker` binding;
  - media's `platformReadsFilePaths` is a `TdlibFileSource` (paths in `nonWebMain`, `readFilePart` on the web), the shape of KotlinConf's `AssetStorage`.
- **detekt:** `FunctionOnlyReturningConstant` ignores `@Provides`, so a provider may return a constant.
- **Checked:** spotless, detekt; JVM tests of impl (279), auth (88), media (3), shared (6, `AppGraphTest`); `shared` for Android, the iOS simulator and `iosArm64`, `web-app` for wasm, `android-app`, `jvm-app` (Metro checks each platform graph there). An auth screenshot test failed once on Compose's `SnapshotStateObserver` threading and passed on the rerun.
- **Nullable fields:**
  - `forwardMessages` and `resendMessages` return `List<Message?>`. td_api.tl says null takes the place of a message that couldn't be sent.
  - The album, a history page and the scheduled messages drop nulls.
  - TDLib never sends a null `LanguagePackString.value` (`LanguagePackManager.cpp:789-835`). The schema's null means "take it from the built-in English pack", so it is read as `Deleted`.
- **Bots only:** `setMessageReactions` and `giftPremiumWithStars` left `ReactionRepository` and `StarGiftRepository`. Nothing called them, and TDLib refuses them for a user.
- **Checked:**
  - impl's 278 JVM tests (the order test included), shared 6 (`AppGraphTest` on real TDLib), auth 88, chats 13, resources 30, media 3, navigation 5, components 42;
  - `shared` compiles for Android, the iOS simulator and `iosArm64`, `web-app` for wasm, `android-app` (`compileDebugKotlin`), `jvm-app`;
  - spotless and detekt.
  - **Not run:** the desktop app (alpha05's receive loop never stops, see the handoff), Android, iOS and the web as apps.

## Sources

- **Metro:**
  - [Graph lifecycle and contributed graph extensions](https://github.com/ZacSweers/metro/blob/main/docs/dependency-graphs.md);
  - [compatibility](https://github.com/ZacSweers/metro/blob/main/docs/compatibility.md): Kotlin 2.5.0 from 1.6.0.
- **The KotlinConf app:**
  - [YearGraph](https://github.com/JetBrains/kotlinconf-app/blob/main/app/shared/src/commonMain/kotlin/org/jetbrains/kotlinconf/di/YearGraph.kt), an extension per year;
  - [ConferenceService](https://github.com/JetBrains/kotlinconf-app/blob/main/app/shared/src/commonMain/kotlin/org/jetbrains/kotlinconf/ConferenceService.kt), which injects its factory;
  - [SessionViewModel](https://github.com/JetBrains/kotlinconf-app/blob/main/app/shared/src/commonMain/kotlin/org/jetbrains/kotlinconf/screens/SessionViewModel.kt), an assisted ViewModel.
- **TDLib:** [Client.h:26-27](https://github.com/tdlib/td/blob/fb93d53452290a7d3baa471e0e527e2a81e3411d/td/telegram/Client.h#L26-L27), on applying in the order received; [td_api.tl:11759](https://github.com/tdlib/td/blob/fb93d53452290a7d3baa471e0e527e2a81e3411d/td/generate/scheme/td_api.tl#L11759), on `updateNewChat` coming before its id.
- **tdlib-kmp:** [#18](https://github.com/td-kmp/tdlib-kmp/issues/18), [#19](https://github.com/td-kmp/tdlib-kmp/issues/19), [#20](https://github.com/td-kmp/tdlib-kmp/issues/20), all three answered in `1.8.71-1.0.0-alpha05`; [docs/client.md at the tag](https://github.com/td-kmp/tdlib-kmp/blob/v1.8.71-1.0.0-alpha05/docs/client.md) ("Order").
- **Telegram X:** [`Tdlib.java`](https://github.com/TGX-Android/Telegram-X/blob/e220807/app/src/main/java/org/thunderdog/challegram/telegram/Tdlib.java) at `e220807`, `ClientHolder.onResult` (lines 377-381).
- **Android:** [data layer](https://developer.android.com/topic/architecture/data-layer), [coroutines best practices](https://developer.android.com/kotlin/coroutines/coroutines-best-practices), [Now in Android](https://github.com/android/nowinandroid).
