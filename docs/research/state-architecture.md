# Where a TDLib client keeps its state, what it costs, and where Kotogram's code fights Kotlin (2026-12-07)

The developer's questions:

- iOS has Postbox and its own MTProto, while we have TDLib. Do we fire requests, keep every answer in one heap and
  subscribe to it?
- Is the cache centralised everywhere, like `AccountState`?
- Isn't each `copy` a copy of huge collections, and do we need special data structures?
- What does Telegram X do?
- Then a critical look at the code, since iOS's paradigm isn't always idiomatic Kotlin.

It follows [state-observation.md](state-observation.md), which compared how clients observe state.

Tags: **[V]** read in source; **[M]** measured here; **[I]** inferred; **[own]** a design of mine, not from a source.

## 0. Answers

1. **What Kotogram is.** TDLib plays the part of Postbox and `AccountStateManager` at once: it keeps its own database
   and caches, talks MTProto and pushes updates. `AccountState` mirrors two things:
   - everything TDLib pushes. TDLib requires this: it sends each object once, and the app "must maintain a cache"
     ([tdlib-survey/04](tdlib-survey/04-unigram-tdlib-contract.md) §1.2);
   - answers that iOS keeps for the whole account (full infos, settings and the like), dispatched as own actions.

   A screen's lists and searches stay outside it, in contexts. So "every answer in one heap" holds for TDLib's pushes
   and for what iOS keeps account-wide, not for the rest.
2. **Every client keeps one cache per account of what TDLib pushes; it is mandatory.** The shapes differ (§2):
   - several mutable holders written by one thread (Telegram X, Unigram);
   - a database with observed windows (iOS);
   - many immutable stores (Pingogram);
   - one immutable value (nngGram, Kotogram).
3. **`copy` is cheap [M].** A whole reduce costs 0.7 µs and 1.6 KB an update at 50,000 users and 10,000 chats. That
   covers the copy of `AccountState`, of the slice, and of the path in the persistent map. Decoding the same update from
   TDLib's JSON costs about the same (0.9 to 1.2 µs, 2 KB). Telegram X's way, writing into a `HashMap` in place, takes
   half the time and a sixth to a tenth of the memory. Persistent maps are why: an update copies the fields of the
   enclosing objects plus one path of a hash trie, never the collection.
4. **Two other costs are hundreds of times larger [M]:**
   - **The chat list's order** is sorted anew on the first read after any position change: 0.41 ms and 176 KB at 3,000
     chats, 1.57 ms and 597 KB at 10,000 (§3).
   - **The fan-out of `changes`:** every follower is resumed for every change. 15 followers cost about 3.9 µs of CPU a
     change, 30 about 8.8 µs: five to twelve times the reduce itself (§3).
5. **Special structures:** entities by id are right as persistent hash maps. An ordered list needs an ordered
   structure:
   - Telegram X moves one entry in a sorted `ArrayList` and tells the screen where it moved (§4);
   - Unigram keeps a `SortedSet`;
   - iOS reads an index in its database through a window.
6. **Telegram X:**
   - DTOs are mutated in place in `HashMap`s under `dataLock`, and listeners are called on the TDLib thread;
   - chat lists are sorted `ArrayList`s;
   - screens copy what they show;
   - it has no snapshots and no atomic view across entities.

   It is safe because one thread writes and readers take the lock or get callbacks.
7. **What fights Kotlin is mostly ownership and wiring, not the immutable state** (§5). The parts that hurt are two
   writers, the fan-out and the sort, then dependencies and lifecycles carried over from iOS. Last comes a Redux
   Toolkit pattern carried over from JavaScript.

## 1. Sources

| What | Commit | Read |
|---|---|---|
| Kotogram | `6280601` and the working tree | `store/*`, `extensions/AccountStoreExt.kt`, `account/*`, `di/AccountModule.kt`, repositories named in §5 |
| Telegram X | `e220807` 2026-12-03 | `Tdlib.java`, `TdlibCache.java`, `TdlibChatList.java` |
| Telegram iOS (Postbox) | `4334a02` 2026-11-30 | `Postbox.swift`, `ChatListView.swift`, `ChatListViewState.swift`, `PeerTable.swift` |
| tdlib-kmp | `1.8.71-1.0.0-alpha04` sources | `TdClient`, `UpdateFlows`, `TdReceiver`, `TdEvent`, `TdJson` |
| Unigram, Pingogram, nngGram, Paper Plane | as in [state-observation.md](state-observation.md) §1 | |
| Android's data layer guide | developer.android.com/topic/architecture/data-layer | quoted in §5 |

## 2. Where the state lives

| Client | Holder | Written by | Ordered list | Where |
|---|---|---|---|---|
| Kotogram | one `AccountState` of 33 slices; entities in `PersistentMap`s | one reducer, called from two paths (§5 F1) | a map of orders, sorted on read | `store/AccountState.kt`, `store/ChatListOrder.kt` |
| Telegram X | `Tdlib.chats`, `TdlibCache` users, groups, full infos: `HashMap`s of mutable DTOs | the TDLib thread, under `dataLock` | a sorted `ArrayList<Entry>` per list | `Tdlib.java:430-435`, `TdlibCache.java:119-165`, `TdlibChatList.java:82` |
| Unigram | `ClientService` dictionaries, services per area | the receive loop | `ChatListService`: a `SortedSet` and a dictionary of orders | [04](tdlib-survey/04-unigram-tdlib-contract.md) §3.1 |
| iOS | Postbox: 73 tables on SQLite with in-memory caches, 68 kinds of views | Postbox's serial queue, one transaction at a time | a database index, read through a window | `Postbox.swift:2069,4220`, `PeerTable.swift:14` |
| Paper Plane | GObjects per entity in maps | the GTK main loop | a `BTreeMap` keyed by order | [04](tdlib-survey/04-unigram-tdlib-contract.md) §3.2 |
| Pingogram | 23 `UpdateStore`s of persistent collections | one collector each | sorted on change | [state-observation.md](state-observation.md) §2 |
| nngGram | one actor's persistent maps, one snapshot | the actor | sorted per event | same |

**How Postbox keeps views cheap.** A view holds only what its screen shows. A chat list view is built around an index
with a count (`ChatListView.swift:539-592`). Each transaction replays its operations into the live views
(`replay`, `:727`; `viewTracker.updateViews`, `Postbox.swift:3596`). Nothing outside a window is materialised or
sorted. That is iOS's answer to the question Kotogram's chat list order raises (§4).

## 3. What it costs [M]

Method: `AccountStore.reduce` called directly on a state built from `updateUser` and `updateNewChat`; JVM 25 on this
Mac, after warm-up. The mix is `updateUserStatus`, `updateChatPosition`, `updateChatLastMessage` and
`updateChatReadInbox` for random ids. Memory is the thread's allocated bytes. The probes are not kept in the
repository. Phones are slower; how much slower was not measured.

| An update | 10,000 users, 3,000 chats | 50,000 users, 10,000 chats |
|---|---|---|
| Reduce into `AccountState`, the mix | 0.71 µs, 1.57 KB | 0.67 µs, 1.60 KB |
| Reduce, a user's status alone | 0.41 µs, 0.94 KB | 0.38 µs, 1.09 KB |
| Telegram X's way: the user copied into a `HashMap` | 0.30 µs, 0.16 KB | 0.33 µs, 0.16 KB |
| Decoding the update from TDLib's JSON (`parseTdObject`) | 1.19 µs, 1.98 KB | 0.93 µs, 1.98 KB |
| A position change, then the main list's order read | 409 µs, 176 KB | 1,571 µs, 597 KB |

| Followers of one `SharedFlow`, each filtering for a class that never comes | CPU a change |
|---|---|
| 1 | 1.8 µs |
| 5 | 6.0 µs |
| 15 | 3.9 µs |
| 30 | 8.8 µs |

The fan-out numbers are noisy, but the trend holds: each follower is resumed for each change, whatever it filters.
Kotogram follows `changes` from 11 `actionsOf` collectors, from `BufferedEvents` and from every open context.
tdlib-kmp avoids this on purpose: `UpdateFlows` keeps a flow per update class, "so a collector of one class isn't
resumed for every other update" (`UpdateFlows.kt`).

The first decoding run used `TdObject.serializer()` and showed 0.74 ms and 1.3 MB an update. tdlib-kmp warns about
exactly this: "The plugin caches no sealed interface's serializer: TdObject.serializer() builds one over every class on
each call" (`TdJson.kt:27`). The library itself decodes with the cached `anyObject`. Kotogram's `FakeTdLib` calls
`TdObject.serializer()` for every event, which only slows the tests.

## 4. Ordered lists

- **Telegram X** (`TdlibChatList.java:365-415`):
  - finds the chat by a linear scan, removes it, finds the new index by binary search and inserts it there;
  - then calls `updateChatMoved(list, chat, prevIndex, newIndex)`, so the screen moves one row;
  - the copy is O(n) array moves, with no sort and no diff.
- **Unigram:** a `SortedSet` of (id, order) pairs, O(log n) a move.
- **iOS:** an index in Postbox, read through a window of the size the screen asks for.
- **Kotogram:**
  - `ChatListOrder` keeps a `PersistentMap<chatId, order>`;
  - its lazy `chatIds` sorts every entry by (order, id) on the first read after any change;
  - the chat list's view reads it whenever the order or a row changes (`DefaultChatListRepository.kt:41-47`);
  - the sort runs on `Dispatchers.Default`, as the screen's `flowOn` puts it, so it costs CPU and garbage, not frames.
- **Option [own]:** keep the sorted ids and derive the next list by moving one id, as Telegram X does, or read only
  the head the screen asks for, as Postbox's window does.

## 5. Kotogram's code, critically

Each finding gives what the code does, what Kotlin, Android or a reference does, and what would change. Severity
first.

**F1. Two writers to the store [V, reproduced].**
- `apply` runs from the update collector and from `dispatch` on the caller's thread.
- `AccountStoreOrderTest` found 97 and 351 of 40,001 changes out of order
  ([state-observation.md](state-observation.md) §7).
- Every reference has one writer per account (§2).
- To change: serialise `apply` with a lock, or confine the account to `Dispatchers.Default.limitedParallelism(1)`. The
  latter is the pattern in `CoroutineDispatcher`'s KDoc, "limitedParallelism(1) pattern".

**F2. Every follower wakes for every change [M].**
- `actionsOf<A>()` is `changes.map { it.action }.filterIsInstance<A>()`.
- Four followers even ask for `actionsOf<Update>()` (`GeneratedFiles`, `FileDownloads`, `ManagedWebProxyCarriers`,
  `FutureLoginTokens`).
- To change: route by class in the store, as tdlib-kmp's `UpdateFlows` does (a map from class to flow, emitted after
  the reduce).

**F3. The chat list's order is sorted on read [M]** (§4).

**F4. A slow follower pins old states [I].**
- `changes` has an unbounded buffer (`extraBufferCapacity = Int.MAX_VALUE`), and each `StoreChange` holds the state
  before and after.
- tdlib-kmp's buffer is unbounded for a reason: the receive loop must never wait. But it holds updates, not two
  states each.
- A follower that suspends on a request during a cold start keeps every intermediate state alive until it catches up.

**F5. Dependencies arrive in a bag [V].**
- `TdlibInstance` (id, client, scope, Koin scope) is declared into the Koin scope at runtime
  (`TdlibInstances.kt:93-95`).
- 49 classes take it. 19 of them use only `instance.scope` or `instance.id`. 18 take both `instance` and `client`,
  although the client is inside the instance; `DefaultBlockedPeersRepository` is one of them.
- `Account` exposes `instance` and `koinScope` to the shell (`account/Account.kt`). Code calls
  `koinScope.get<…>()` at runtime in five places, e.g. `SharedAccountContext.kt:150,222` and
  `DesktopNotifications.kt:73`.
- Android's data layer guide: "the repository takes data sources as dependencies in its constructor". It also says to
  scope an instance "to the class that owns the lifecycle of that flow", with dependencies "managed and … scoped to
  dependency containers".
- To change: inject `TdClient`, `AccountStore` and the account's `CoroutineScope` (a Koin qualifier) where they are
  used, keep `koinScope` inside `core:telegram`, and drop `start(instance)`'s parameter. All 15 managed operations are
  `scopedOf` in an account scope already (`di/*Module.kt`), so they can take the instance in the constructor.
- The bag itself has a precedent: TelegramCore passes `Account` into its contexts (`BlockedPeersContext(account:)`). In
  Swift, ownership travels with the object; in Kotlin, a scope inside a bag hides who ends it.

**F6. Lifecycles follow iOS's ownership, which Kotlin doesn't have [V].**
- One account has several ends:
  - the TDLib instance;
  - the coroutine scope, cancelled in `releaseClosed`;
  - the Koin scope, closed by a 1-second timer (`closeAfterScreens`);
  - the screens and their ViewModels;
  - contexts, closed by hand.
- On iOS, `deinit` ends a context with its last owner (`BlockedPeersContext.swift:65`). Kotlin's tools are structured
  concurrency and DI scopes:
  - Koin 4.2.2's `onClose` on a definition and `Scope.registerCallback`;
  - `ViewModel.addCloseable` for what a screen holds.
- No ViewModel uses a context yet, so changing this now is cheap.

**F7. A Redux Toolkit idiom in Kotlin [V].**
- About 160 `on<A>` cases are routed by `KClass` through a runtime table (`AccountStore.routesOf`). Each case is typed
  `S.(Any) -> S` and casts.
- Kotlin's own tool for "which update is this" is `when` over the sealed `Update`. It gives smart casts and no route
  table, and Pingogram's reducers are written that way.
- The store's purity and actions don't depend on the DSL. It is a style cost, lowest priority.

**F8. One state for the whole account against a repository per type of data [V, own option].**
- Android's guide says to "create a repository class for each different type of data", and that "different
  repositories in your app might have different sources of truth".
- In Kotogram, repositories are selectors over one `AccountState`.
- What one state buys: atomic reads across slices, and one place that orders TDLib's updates.
- The guide's shape can keep the second one, if one ordered loop feeds per-area stores, each owned by its repository
  [own]. Reads across areas then `combine` and see every area after each whole update.
- Whether that is worth a rewrite is the developer's call. F1 to F6 don't need it.

**F9. Paginator's types in the public API** (`PagedContext.state: StateFlow<PaginatorUiState<T>>`), from the pagination
review: every upgrade of the library changes Kotogram's API.

**F10. Own actions after commands [V].**
- **When they run.** 118 calls to `dispatch`. About 40 record an answer of TDLib (`…Loaded`); the rest record a
  command's effect after TDLib answered success. None runs before TDLib answers.
- **What TDLib's success means.** For almost every command we follow, TDLib sets the promise when the server's answer
  comes (`Requests.cpp`). There are two exceptions:
  - `setMessageSenderBlockList` applies at once and answers, then syncs through its binlog. On a server error it
    reloads the chat's full info, and its updates correct the state (`MessagesManager.cpp:16362-16409`,
    `DialogManager.cpp:1089-1112`).
  - Recently found chats are local only.
- **An own action that overrides TDLib.** `setUserPrivacySettingRules`: TDLib sends `updateUserPrivacySettingRules` with
  the rules the server returned, then answers (`PrivacyManager.cpp:196-215`). Our `RulesChanged` with the rules we sent
  comes last and replaces them (`DefaultPrivacyRepository.kt:46-50`). iOS discards the server's answer to
  `account.setPrivacy` too, but there the screen holds the value, not the store that TDLib's updates write.
- **An own copy of what TDLib keeps.** `closeFriendIds` is set from requests only. TDLib keeps `User.isCloseFriend` and
  announces changes from other devices in `updateUser`, which the list doesn't follow.
- **Own guesses of the server's logic:**
  - `EmojiStatusSet` reorders the recent statuses as the server is expected to;
  - `TopicRemoved` follows any 400 from `GetForumTopic` (`ManagedForumTopics.kt:37-41`);
  - `BlockListChanged` becomes `Removed` for a sender blocked into another list (the count bug).
- **A rule to adopt [own]:**
  - dispatch only what TDLib doesn't announce;
  - when TDLib returns the result, dispatch the result, not the request;
  - never restate what an update already carried.

## 6. Android clients

| Client | One account's container | State and its writer | Observation | Lifetime | Own changes |
|---|---|---|---|---|---|
| Telegram for Android (DrKLO, 13.4.4, `7606ec2` 2026-12-04) | per-account singletons in static arrays: `AccountInstance[]`, `MessagesController[]`, at most 4 accounts (`UserConfig.java:29`); every component takes `currentAccount` (`BaseController.java:8`) | `ConcurrentHashMap`s of users and chats mutated in place (`MessagesController.java:149-151`); dialogs in an `ArrayList`, re-sorted whole by `sortDialogs`, called from 39 places; SQLite on a `storageQueue` per account (`MessagesStorage.java:240`) | `NotificationCenter` per account, posting only on the main thread (`NotificationCenter.java:604,676`) | the process: never destroyed | optimistic: `blockPeer` edits the list and the count, then sends with an empty callback (`MessagesController.java:6760-6797`) |
| Telegram X | `TdlibManager.accounts`, a `TdlibAccount` with one `Tdlib` each (`TdlibManager.java:305`) | mutable DTOs under `dataLock`, the TDLib thread (§2) | listeners per id | the account | follows TDLib's updates: removes a blocked sender only when present |
| Pingogram | a Dagger component per account; a switch restarts the activity ([02](tdlib-survey/02-kotlin-clients.md) §3.1) | 23 stores | `StateFlow`s | the account | screen state in ViewModels |
| plume (design, `docs/navrh-vice-uctu.md`) | an isolated `koinApplication` per account, not a Koin scope | stores per repository | `StateFlow`s and signals | the account; the container's `close()` | none seen |
| Kotogram | a Koin scope per instance, a second scope while signing in, a coroutine scope, and a timer that closes the Koin scope 1 s later | one reducer, from two paths | views | several ends (F6) | own actions after TDLib's answer (F10) |

**plume's reasons for a container instead of Koin scopes**, translated: `createdAtStart` doesn't work in a scope,
and the account's stores depend on it. A scope lives inside the global Koin, so a `get()` without the scope silently
returns a global instance or fails at runtime. And scopes are built for short lifecycles (a screen, a flow), while an
account lives as long as it is signed in. Koin 4.2.2 has `koinApplication(createEagerInstances = true)` and
`close()`. plume checked both with `javap`, and I didn't re-check.

**The official client's sort** re-sorts all dialogs in place, so a full sort is fine in practice when it allocates
nothing. Kotogram's sorts boxed map entries (176 KB a read at 3,000 chats). F3 is about garbage, not correctness.

**Both official clients keep one container per account that writes from one place and lives with the account.** The
container is a set of singletons in Telegram for Android and `Tdlib` in Telegram X.

## 7. The plan, for the developer's approval

Keep:
- TDLib as the source of truth;
- one ordered writer;
- immutable state on persistent maps, and views over it;
- contexts as lists screens own;
- `Either`;
- the workarounds for facts of TDLib, the platforms and the libraries. That is most of `core:telegram`'s 45.

Change:
1. **One container per account.** It owns the `TdClient`, the account's dispatcher and coroutine scope (cancelled when
   it closes), one `AccountStore`, the managed operations created eagerly, and the repositories.
   - Sign-in screens use the same container, as in both official clients: the second scope and the second store go.
   - The container closes when the account is released and its screens are gone, with no timer.
   - Decision: a Koin scope with `onClose`, or an isolated `koinApplication` as plume does.
2. **One writer:** a serial dispatcher for the account, or a lock in `apply` (F1).
3. **Constructor injection** (F5):
   - no `TdlibInstance` bag;
   - no `koinScope` in `Account`;
   - no `get()` at runtime;
   - no parameter in `start`.
4. **Contexts closed by their ViewModel** through `addCloseable` (F6).
5. **The store:**
   - routing by class (F2);
   - no old states pinned by a slow follower (F4);
   - a chat list order without a boxed sort on every read (F3).
6. **Own actions by the rule in F10.**

For the developer to decide:
- the reducers' style (F7);
- one state against stores per area (F8);
- Paginator's types in the API (F9).

## 8. Not verified

- **Measurements** are from one JVM on a fast Mac. They give proportions, not a phone's milliseconds.
- **The fan-out probe** used a bare `SharedFlow` with idle followers, not Kotogram's followers, which also do work.
- **F4** is inferred from the buffer and the change's fields; nothing was measured under a slow follower.
- **iOS's view cost** was read, not measured.
