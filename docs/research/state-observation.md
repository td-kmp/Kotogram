# How TDLib clients collect state and let screens observe it (2026-12-07)

The question: what TDLib clients, Kotlin ones first, do to fold TDLib's updates into state and to give screens
observable values. It builds on the survey of 2026-11-03 ([tdlib-survey](tdlib-survey/README.md)): this pass re-read the
clients that changed since, added the ones created since, and asked this one question across languages.

Tags: **[V]** read in source at the commit in §1; **[S]** seen by a script only; **[I]** inferred.

## 0. Findings

1. **Every mature client outside Kotlin folds updates on one thread, in TDLib's order, into one cache per account.**
   Order across entities comes from the thread, not from code. Telegram X applies on the TDLib thread and calls its
   listeners there ([03](tdlib-survey/03-telegram-x.md) C1). Unigram's `ClientService` runs on its receive loop
   ([04](tdlib-survey/04-unigram-tdlib-contract.md) §3.1). Paper Plane, telega.el, telegram-react, meegram2 and
   BetterTG run on their UI loops [V].
2. **Kotlin clients split the folding across coroutines, and the large ones paid for it.** Pingogram has 23
   `UpdateStore`s, each its own collector [V]. Hortay and TGWrist buffer field updates that overtook `updateNewChat`
   ([02](tdlib-survey/02-kotlin-clients.md) A3). plume, a KMP client started on 2026-11-22, writes that collectors
   writing one chat map let an old snapshot undo newer updates. It moved to one writer per property [V]. Three Kotlin
   clients have one writer: nngGram (an actor), pixelGram-android (a one-thread dispatcher) and Kotogram (one reducer).
3. **A screen observes a value in one of four ways** (§3): a selector over a state flow, a listener per id, a "changed,
   read again" signal, or a request followed by filtered updates. Only the last has a gap built in.
4. **Everyone who got "subscribe before you ask" right wrote it down.** Pingogram's store subscribes UNDISPATCHED in its
   constructor; so do tdl-coroutines and plume's `changesFromSubscription`, and plume's `CLAUDE.md` states it as a rule.
   The Flutter client breaks it. Kotogram has it by construction: the store subscribes before the first request, and
   every read is a view of the store.
5. **Values TDLib sends only when asked are kept, asked for and then followed.** Telegram X's `userFull(id)` returns the
   cached full info and asks again. Kotogram's `askedView` (ask when missing) and `refreshedView` (ask every time) are
   the two halves of it.
6. **Lists TDLib doesn't keep belong to the screen** in Telegram X, Unigram and Pingogram; telega.el keeps its
   blocked ids for the whole account. Only Telegram X also follows changes made elsewhere, and it removes a sender only
   when the list holds it (§5). Kotogram's `PagedContext` is Telegram X's model plus a count.
7. **Some clients coalesce changes before the UI**: BetterTG every 100 ms, pixelGram-android every 50 ms, telega.el
   through a list of dirty chats. Telegram X, Unigram and Kotogram deliver each change. Nobody published a measurement.
8. **No library keeps state.** tdl-coroutines gives 202 typed flows over one buffered `SharedFlow` without replay
   (`TdlClient.kt:693`, `TdlRepository.kt:53-56`); td-ktx and ktd are the same idea
   ([02](tdlib-survey/02-kotlin-clients.md) §2.2). Every client builds its own cache.

## 1. Sources

| Client | Language, UI | Commit | Read |
|---|---|---|---|
| Telegram X | Java, Views | `e220807` 2026-12-03 | `SettingsBlockedController`, `TdlibCache.userFull`; the rest from [03](tdlib-survey/03-telegram-x.md) |
| Unigram | C#, WinUI | `2c9ea0c` 2026-12-03 | `IncrementalCollection`, `SettingsBlockedChatsViewModel`; the rest from [04](tdlib-survey/04-unigram-tdlib-contract.md) |
| Paper Plane | Rust, GTK 4 | `ab48a3e` 2024-06-16 | from [04](tdlib-survey/04-unigram-tdlib-contract.md) §3.2 |
| telega.el | Emacs Lisp | `7ed9347` 2026-12-07 | `telega-core.el`, `telega-tdlib-events.el` |
| telegram-react (tdweb) | JS, React | `2f372ab` 2021-12-22 | `ChatStore`, `ChatTile`, `TdLibController` |
| BetterTG | Swift, SwiftUI | `fc76ab9` 2026-12-05 | `TelegramChatListStore` |
| telegram-flutter | Dart, Flutter | `8e639d8` 2025-09-21 | `UserDataSource` |
| meegram2 | C++, Qt | `11e4519` 2025-01-03 | `StorageManager` |
| Pingogram | Kotlin, Compose | `daf26e3` 2026-12-07 | `UpdateStore`, `BlockedUsersViewModel`, `TdlibBlockListRepository` |
| plume | Kotlin, CMP (Android, iOS, desktop) | `cd87251` 2026-12-07 | `CLAUDE.md`, `ChatStores`, `UpdateSignals`, repository interfaces |
| pixelGram-android | Kotlin, Compose | `7dc9e2c` 2026-12-06 | `TdStore` |
| nngGram | Kotlin, CMP (JVM) | `dfe72d2` 2026-11-24 | `ChatController` |
| tdl-coroutines | Kotlin library (KMP) | `f05b536` 2026-11-17 | `TdlRepository`, `TdlClient` |
| 51 more Kotlin repositories | | from `inventory.tsv` and a search for repositories created since | update handlers and state holders [S] |

The 51 include the clients of the earlier survey (Hortay, TGWrist, Yougram, TMPlayer, Aether, Mategram, GhostGram,
Compound, …) and newer ones (TuxunGram, tg9, Wayles, Unlimited-Cloud). Two manga readers and a fork of Pingogram among
them are left out of §2. Moc (Swift, last commit 2023) was only scanned.

## 2. Where updates become state

| Client | Writer | State | Order across entities | Where |
|---|---|---|---|---|
| Telegram X | the TDLib thread | caches under `dataLock`; DTOs copied over in place | by the thread | [03](tdlib-survey/03-telegram-x.md) C1, C2 |
| Unigram | the receive loop | `ClientService` dictionaries | by the thread | [04](tdlib-survey/04-unigram-tdlib-contract.md) §3.1 |
| Paper Plane | the GTK main loop | a GObject per entity, a property per shown field | by the thread | [04](tdlib-survey/04-unigram-tdlib-contract.md) §3.2 |
| telega.el | Emacs's one thread | hash tables of plists (`telega--chats`, `telega--info`, `telega--full-info`), set in place | by the thread | `telega-core.el:294`, `telega-tdlib-events.el:254-266` |
| telegram-react | the JS thread: `TdLibController` emits each update to every store in turn | a `Map` per store; a change stores a copied object | by the thread | `TdLibController.js:90`, `ChatStore.js:289-297,471-474` |
| meegram2 | Qt's thread: `StorageManager` | objects in `m_chats`, set in place | by the thread | `StorageManager.cpp:148-154` |
| BetterTG | `@MainActor` `consume(update)` | dictionaries per entity | by the actor | `TelegramChatListStore.swift:11,76` |
| Kotogram | one reducer, `AccountStore.apply` | one immutable `AccountState` in a `StateFlow` | by the reducer; see §7 | `store/AccountStore.kt` |
| nngGram | one actor, `ChatController`, confined by `enqueue` | persistent maps and mutable fields, published as one `ChatSnapshot` | by the actor | `ChatController.kt:23-36` |
| pixelGram-android | `Dispatchers.Default.limitedParallelism(1)` | `HashMap`s, DTOs mutated in place, published as a `StoreSnapshot` | by the dispatcher | `TdStore.kt:157,183,199` |
| Pingogram | 23 `UpdateStore`s, one collector each | a persistent collection per store, a pure reducer | within each store only | `TdlibUpdateCache.kt:40` |
| plume | each repository's own `allUpdates` subscriptions | `ChatStores`: one map per chat property, one writer each, under the repository's lock | per property only | `ChatStores.kt:14,87` |
| Hortay, TGWrist, Yougram, TMPlayer | a collector per update type or per screen | maps; race buffers in Hortay and TGWrist | none | [02](tdlib-survey/02-kotlin-clients.md) §4.1 |
| Aether, weargram, 50gram | a `launch` per update | `ConcurrentHashMap`s, mutated in place | none | [02](tdlib-survey/02-kotlin-clients.md) A1 |

**plume is the only client that wrote down what splitting costs.** Its `CLAUDE.md` says (translated from Czech):
"Updates to one chat arrive in different coroutines, and the order between them doesn't hold. Every subscription is its
own `launch` and often reads more before it writes, so a later update finishes before the one before it." The class
comment of `ChatStores` adds that more than twenty update subscriptions and three snapshot paths wrote whole entries of
one `chatId → ChatSummary` map. An older snapshot then brought a deleted chat back and marked a read one unread, and
an update for a chat not yet written was lost. Its fix: one map per property, each with one writer; a snapshot
(`updateNewChat`, `getChat`) fills only properties no update has written yet.

It also needed two more rules, both because a collector started late:

- the chat list repository is created eagerly: created lazily, it subscribed about 480 ms after
  `authorizationStateReady` and missed the first `updateNewChat`s;
- after `loadChats`, chats are read again with `getChats` and `getChat`.

A store that subscribes before the first request needs neither.

## 3. How a screen observes one value

| Shape | Clients | First value | Changes | Gap | Lifetime |
|---|---|---|---|---|---|
| A selector over a state flow, compared by identity or equality | Kotogram `view`; Pingogram's derived `chat(id)`; nngGram's snapshot projection; plume's `chats(folder): StateFlow` | the state's current value | the state flow | none: the state is already subscribed | the collector |
| A listener per id or per type | Telegram X: weak lists per id; Unigram: `EventAggregator`, weak and synchronous; telegram-react: `ChatStore.on('updateChatTitle')`, the component filters by id (`ChatTile.js:80-150`); Paper Plane: `notify::<property>`; meegram2: the `chatUpdated(chatId)` signal | read from the cache when subscribing | a callback on the applying thread | Telegram X copies and subscribes in one runnable on the TDLib thread ([03](tdlib-survey/03-telegram-x.md) C3) | weak references; unsubscribe on destroy |
| "Changed, read again" | BetterTG: `changes` sends the set of changed chat ids at most every 100 ms (`TelegramChatListStore.swift:30,415-423`); telega.el: dirty chats, then `telega-chat--update` redraws; pixelGram-android: a dirty counter sampled every 50 ms publishes a whole `StoreSnapshot`; plume: `profileUpdates(chatId): Flow<Unit>`, conflated | a read after the first signal | a read per signal | plume subscribes UNDISPATCHED before the first signal (`UpdateSignals.kt:27`) | the collector |
| A request, then filtered updates | telegram-flutter: `getUserAsStream` = `fromFuture(getUser(id)).concatWith(updates)` (`user_data_source.dart:33-39`); TelegramExample; Compound | the answer | `updates.where(id)` | yes: updates that arrive during the request are lost; Compound papers over it with `replay = 500` ([02](tdlib-survey/02-kotlin-clients.md) A4) | the collector |

A flow per key with a reference count is the selector shape with eviction: Hortay's files by `subscriptionCount`,
Pingogram's observed files ([02](tdlib-survey/02-kotlin-clients.md) B14). Kotogram keeps files apart the same way:
`DefaultFileRepository` follows `actionsOf<UpdateFile>()`.

## 4. Values TDLib sends only when asked

- **Telegram X:** `userFull(userId)` returns the cached full info, or null. It sends `GetUserFullInfo` whenever
  `allowRequest` is true, which is the default (`TdlibCache.java:1110-1129`). The answer goes through the same handler
  as the update, and listeners hear `onUserFullUpdated`.
- **telega.el** keeps full infos in `telega--full-info`, filled from `updateUserFullInfo`
  (`telega-tdlib-events.el:180-183`).
- **plume** reads again on a signal: `profileUpdates(chatId)` emits once on subscription and again on each relevant
  update (`ProfileRepository.kt:202`).
- **telegram-flutter** asks every time and keeps no full infos (`getUserFullInfo` in `UserDataSource`).
- **Kotogram:**
  - `askedView` asks when the store lacks the value, then views it;
  - `refreshedView` asks every time and views the store meanwhile (`extensions/AccountStoreExt.kt:37-52`).

  Together they are Telegram X's `userFull(id, allowRequest)` [I].

## 5. Lists TDLib doesn't keep: the blocked senders

| Client | Owner | Next offset | End | Changes made elsewhere | Count |
|---|---|---|---|---|---|
| Telegram X | the screen (`SettingsBlockedController`) | the loaded count | `offset <= totalCount` | `onChatBlockListChanged`: added when blocked into this list and absent, removed only when present (`:374-392`) | not shown |
| Unigram | the screen's `IncrementalCollection` | `Items.Count` | an empty page | not followed; its own block and unblock edit the list (`SettingsBlockedChatsViewModel.cs:39-54`) | not kept |
| Pingogram | the ViewModel's `MutableStateFlow` | loaded minus re-blocked | nothing new, or the total reached | not followed; its own unblock edits the list and lowers the total (`BlockedUsersViewModel.kt:118-186`) | from the page, then its own edits |
| telega.el | the account (`telega--blocked-user-ids-alist`) | its own counter | | from `updateUserFullInfo`, citing tdlib/td#1669: the user leaves every list that holds them and joins the new one (`telega-tdlib-events.el:185-201`) | read, not kept |
| pixelGram-android | a composable's `produceState` | 0, limit 100 | one page | not followed | `totalCount` |
| Kotogram | the screen's `PagedContext` | the loaded count | the total reached, or an empty page | `store.changes`: `UpdateChatBlockList`, `UpdateUserFullInfo` and its own `BlockListChanged` | adjusted by changes past the loaded pages |

Telegram X removes a sender only when the list holds it, and Kotogram's `BlockListChanged` case doesn't. It emits
`Removed` for a sender blocked into another list, so the count drops for someone who was never in the list. A probe test
reproduced this on 2026-12-07 and was then removed.

## 6. Delivery to the screen

- Kotlin clients give each screen one `StateFlow` built with `combine` and `stateIn`. In plume, `WhileSubscribed`
  appears 63 times [S].
- Coalescing before the UI:
  - BetterTG: 100 ms;
  - pixelGram-android: `sample(50)`;
  - telega.el: a list of dirty chats.

  Telegram X and Unigram deliver every change; Kotogram's `view` delivers every distinct value.
- Rows are mapped off the main thread with memoisation in Pingogram ([02](tdlib-survey/02-kotlin-clients.md) B8).
  Kotogram's design keeps the same ([design/telegram-core.md](../design/telegram-core.md) §3).

## 7. What this says about Kotogram (own reading)

- **The shape is the majority's.** One writer per account, in TDLib's order, is what Telegram X, Unigram, Paper Plane,
  telega.el, telegram-react, meegram2 and BetterTG get from their one thread. nngGram and pixelGram-android built it in
  Kotlin. The Kotlin clients that split the writer are the ones with race buffers and with rules for eager construction
  and for merging snapshots (§2).
- **What is our own.** No other TDLib client folds updates into immutable state with reducers: that is Redux's design.
  Pingogram's pure reducers come nearest, but each covers one store.
- **"Subscribe before you ask" holds by construction** (§3, §4): `askedView` and `refreshedView` need no rule of their
  own.
- **One gap in "one writer", reproduced:**
  - `AccountStore.apply` runs on two paths: the update collector in the account's scope, on `Dispatchers.Default`
    (`di/AccountModule.kt:38`), and `dispatch` from a repository's caller.
  - `state.update` keeps the state right, but `changes.tryEmit` comes after the update. Two concurrent calls to `apply`
    can therefore emit their `StoreChange`s in the opposite order to the state's changes.
  - `AccountStoreOrderTest` (jvmTest) shows it. It sends 20,000 updates through the real `TdClient` over `FakeTdLib`,
    and another thread dispatches one action after each update applied. In two runs, 97 and 351 of 40,001 changes
    didn't start where the one before them ended. With reducing, setting and emitting under one lock (a trial, not
    kept), there were 0.
  - A context that applies events built from each change's `before` and `after` applies them out of order.
  - Every client in §2 that orders by construction has one applier, and Redux's `dispatch` runs on one thread.
- **Coalescing is open.** Nobody measured what a cold start's burst (thousands of `updateNewChat`, `updateUser` and
  `updateChatPosition`) costs Kotogram's views and screens. BetterTG and pixelGram-android coalesce without a published
  measurement either.

## 8. Not verified

- Nothing was run except Kotogram's probe test (§5) and `AccountStoreOrderTest` (§7).
- **The 51 [S] repositories:** a script classified them by counting update handlers and state holders. Their rows in
  §2 come from the earlier survey or from one file read.
- **Telegram X and Unigram:** their threading comes from the earlier reports and was not re-read.
- **To re-run:** clone shallow and sparse. `git clone --depth 1 --filter=blob:none --no-checkout`, then
  `git sparse-checkout set --no-cone '*.kt' '*.java' '*.swift' '*.dart' '*.el' '*.js'`, then `git checkout`.
