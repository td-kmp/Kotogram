# `core:telegram`: Kotogram's TelegramCore over TDLib (proposal)

Status: **approved on 2026-12-05** and built area by area. Each area is researched first: TelegramCore (iOS), Telegram
Desktop, Telegram X and TDLib's source at the version in use. It is then written anew after iOS, with Kotlin and Koin
(`docs/research/core-telegram/`). The developer's answers changed three things from the proposal below:

- the parts are injected `XRepository` interfaces;
- there is one `AccountStore`;
- nothing has to stay compatible.

Stages:

1. Accounts and TDLib instances: done ([01-accounts.md](../research/core-telegram/01-accounts.md)).
2. Connection, presence and proxies: done ([02-connection.md](../research/core-telegram/02-connection.md)).
3. Localization and countries: done ([03-localization.md](../research/core-telegram/03-localization.md)).
4. The account's store, the chat list, folders, forums and topics: done ([04-chat-list.md](../research/core-telegram/04-chat-list.md)).
5. Messages, history and sending: done ([05-messages.md](../research/core-telegram/05-messages.md)).
6. Files, progress, downloads, storage; the image pipeline in `core:media`: done ([06-files.md](../research/core-telegram/06-files.md)).
7. Background work for sending and downloads, the same on Android and iOS: done, not yet checked on a device ([07-background.md](../research/core-telegram/07-background.md)).
8. Signing in and the account's two-step verification, the last old `domain` and `data` moved in: done ([08-auth.md](../research/core-telegram/08-auth.md)).
9. Notifications and push: the settings, TDLib's notification API, registering every account's token and processing a push; the desktop's notifications through Nucleus: done ([09-notifications.md](../research/core-telegram/09-notifications.md)).
10. Everything one does in a chat, in five parts (what a chat sends; secret chats; a message's actions; the chats' methods; gifts): all five built ([10-chat.md](../research/core-telegram/10-chat.md)).
11. Account and privacy (iOS's `AccountData` and `Privacy`): the profile, phone number change, terms of service, privacy
    rules, sessions and websites, the account's lifetime, close friends, read date and new chat privacy. The cloud
    password, the login email and deleting the account are stage 8's. Built ([11-account.md](../research/core-telegram/11-account.md)).
12. Links (iOS's `Resolve`): `t.me` and `tg://` links, deep links, a user by phone number or link, support. Built ([12-links.md](../research/core-telegram/12-links.md)).
13. Chat themes and backgrounds (iOS's `Themes`). Built ([13-themes.md](../research/core-telegram/13-themes.md)).
14. Stories (iOS's stories in `Messages`). Built ([14-stories.md](../research/core-telegram/14-stories.md)).
15. Bots and Web Apps: mini apps, the attachment menu, commands, a guard bot's approval of a join. Built ([15-bots.md](../research/core-telegram/15-bots.md)).
16. AI (iOS's `Agent`): summaries, composing and fixing text. Built, without the agent and a chat's style, which
    TDLib lacks ([16-ai.md](../research/core-telegram/16-ai.md)).
17. Calls and video chats: TDLib's signalling; the media engine (tgcalls, WebRTC) is a native part of its own. Built: TDLib's side, the media engine later ([17-calls.md](../research/core-telegram/17-calls.md)).
18. Suggestions from the server, Premium, the app's configuration (iOS's `Notices`). Built ([18-notices-premium.md](../research/core-telegram/18-notices-premium.md)).
19. Importing history from other messengers (iOS's `HistoryImport`). Built: TDLib's requests ([19-history-import.md](../research/core-telegram/19-history-import.md)).
20. Telegram Passport (iOS's `SecureId`). Built: TDLib's requests ([20-passport.md](../research/core-telegram/20-passport.md)).
21. The TON wallet (iOS's `Wallet`), and on-chain gifts with it. Built: TDLib's side, signing later ([21-ton.md](../research/core-telegram/21-ton.md)).

Left for later: boosts and statistics with revenue, business, communities, folder links, channels' direct-messages
topics, welcome messages. Not built: iOS's `Feed` (TDLib 1.8.71 has no API for it) and Postbox's own infrastructure
(`Data`, `OrderedLists`, `ItemCollections`, `ItemCache`, `Preferences`), which TDLib replaces. The order was agreed
with the developer on 2026-12-06: everything iOS's TelegramCore has, TON included.

Decided on 2026-12-05, after how Telegram for iOS splits it:

- **A feature is screens only**, `feature:x:{api,impl}`, as iOS's UI modules (ChatListUI, SettingsUI). Its data goes into
  `core:telegram`.
  - connection, language and media have no screens and go there whole. iOS keeps connection in TelegramCore
    (`Network.connectionStatus`, `Network.swift:15-20, 1005`) and language packs and countries in
    `TelegramEngine.Localization`.
- **The foreground signal** is fed to `core:telegram` by the app shell, as iOS's `AppDelegate` sets
  `isInForegroundPromise` (`AppDelegate.swift:1714, 2188`) for `AccountStateManager`'s `inForeground` and
  `shouldKeepOnlinePresence` (`:138-139`).
- **UI strings from a language pack** are built by `core:resources` over `core:telegram:api`, as iOS's
  `TelegramPresentationData` (`PresentationStrings`) depends on TelegramCore.
- **A sign-in has its own, independent Koin scope**, `UnauthorizedAccountScope`, as iOS's `TelegramEngineUnauthorized`.
  - It holds its own parts and operations and is created with the instance, before its first request.
  - Linking it to the account's scope breaks Koin: `Scope.getAll` adds every linked scope's definitions, and every scope
    links to the root (Koin `Scope.kt:526-529`, `ScopeRegistry.kt:73`), so root definitions came twice.

## 0. Why

- **TDLib's model is one stream per account.** It sends one in-order stream of updates per account. The app "must
  maintain a cache" of chats, users, basic groups, supergroups and secret chats from it (getting-started, quoted in
  [tdlib-survey/04](../research/tdlib-survey/04-unigram-tdlib-contract.md) §1.2).
- **That cache already lives inside `feature:chats`.** `ChatStore` is the account's store: it holds chats, users,
  supergroups, secret chats, options, stories, topics, folders and counters. Any other screen that needs a user (a
  profile, contacts, messages) would depend on the chats feature, or keep a second store out of step with the first
  ([architecture.md](../architecture.md) §5: "Two followers see the updates in order but not in step").
- **Some work spans features.** Folders and badges need a shared, hot view and an operation that asks TDLib for more
  ([folders-and-badges.md](../research/folders-and-badges.md)). Push, background work, notifications, downloads and the
  online status need the whole account.
- **Every reference keeps this layer in one place:**
  - TelegramCore's `TelegramEngine`, with parts: `peers`, `messages`, `data`, `resources`, `auth`, `localization`, …
    (`TelegramEngine/TelegramEngine.swift:12-100`);
  - Telegram X's `Tdlib` with its managers;
  - Unigram's `ClientService` with its services;
  - Now in Android's `core:data`, which holds every repository while features are UI.

## 1. What TDLib already is, and what is left

| TelegramCore (iOS, macOS) | TDLib | `core:telegram` |
|---|---|---|
| MTProto, update sync, database, holes, unread counters, persistence | does it | nothing |
| Postbox's views: reactive reads | updates only; the app keeps the caches | **store**: one reducer per account |
| `engine.data.subscribe(Item)`: one computation for every subscriber | — | **views**: hot `StateFlow`s held by the account |
| Managed operations (`managedChatListHoles`, …) | preloads its own database | **managed operations**: followers that ask TDLib for more |
| Engine functions (`engine.peers.…`) | requests | **commands**: suspend functions returning `Either` |
| `Account`, `SharedAccountContext` | — | the account runtime (today's `core:account`) |
| `SharedWakeupManager`, pushes, `BGTaskScheduler` (TelegramUI) | `registerDevice`, `getPushReceiverId`, `processPushNotification` | **platform hosts**, §4 |

Nothing here copies TDLib's classes. They stay the model, as now.

## 2. Modules

```
:core:telegram:api      what features see: one interface per area (repositories), TDLib's io.xbot.tdlib.api classes,
                        own models only where TDLib has none (ChatFolders); no io.xbot.tdlib.client
:core:telegram          the only module with TdClient: accounts, stores, views, managed operations, repositories,
                        platform hosts; replaces core:account and every feature:x:data
:core:telegram:testing  fakes of the api's interfaces for features' tests (Now in Android's core:testing)
:feature:x:api          navigation keys, as now
:feature:x:impl         screens, ViewModels, the presentation mapping; depends on core:telegram:api
:feature:x:domain       only for use cases worth sharing (optional in Now in Android)
```

- **Builds stay incremental.** A change inside `core:telegram` recompiles it and `shared`; features see only `:api`.
- **Detekt's `ForbiddenImport`** on `io.xbot.tdlib.client.*` then allows one module instead of every `data`.

## 3. Inside an account

```
TdClient.updates ──► AccountStore: one reducer, in order, sub-reducers per area
                        │ state: StateFlow<AccountState>  (TDLib's classes)
                        ├──► views: hot StateFlows, memoised by identity ──► repositories' read members ──► features
                        └──► managed operations react to the state ──► TdClient.send(…)
features ──► repositories' commands (suspend, Either) ──► TdClient.send(…)
platform hosts ──► the account's activity reasons ──► keep the process and the network alive (§4)
```

- **Store.**
  - One per account: today's `ChatStore` and its reducers, widened to every cache.
  - Data that changes often and that nothing needs in step gets a store of its own: file progress (`updateFile`), as
    Telegram X and Unigram keep files apart.
- **Views.**
  - What the first frame needs is a `StateFlow` built once in the account's scope and read synchronously: folders and
    counters, the connection state, the signed-in user.
  - Keyed reads (`chat(id)`, `chatList(list)`) are flows over the state, compared by identity.
  - List rows keep the memoising mapper in `impl`.
- **Managed operations** are `AccountUpdates` followers. They decide from TDLib's state only, never from our own flags:
  - `NetworkType` exists;
  - `ChatListFill` makes TDLib count every list; it is `managedChatListHoles`;
  - `OnlinePresence` sets the `online` option ([online-status.md](../research/online-status.md));
  - `PushRegistration` calls `registerDevice` per account, with the other accounts' user ids;
  - `Notifications` follows TDLib's notification API;
  - `FileDownloads`.
- **Commands** are `sendCatching` with `Either`, as now.
- **The signed-out state.** Telegram has `TelegramEngineUnauthorized`; here the same account scope exposes only the auth
  repository until `authorizationStateReady`.

## 4. Platform: background work

**The account's activity reasons.** An account stays awake while it has a reason:

- the UI shows it;
- there are messages to send, uploads or downloads;
- a push is being processed;
- a call, audio or live location is running.

This combines Telegram X's references (`REFERENCE_TYPE_*`, [telegram-x-sessions.md](../research/telegram-x-sessions.md)
§3, which closes idle instances) and iOS's `AccountTasks` (`SharedWakeupManager.swift:13-38`). The reasons decide two
things: whether the account's TDLib stays open, and which mechanism keeps the process alive.

| | Push | Work that must finish after the app leaves | User-visible ongoing work | Fallback |
|---|---|---|---|---|
| Android | FCM → `getPushReceiverId` (synchronous, no instance) picks the account → `processPushNotification` under a wake lock (Telegram X `PushProcessor.java:65-91, 152-200`) | `WorkManager` work, one per account, with a network constraint (Telegram X `SyncTask`) | a foreground service of the matching type: `phoneCall`, `mediaPlayback`, `location` (Telegram X's manifest). User downloads and uploads: Android 14's user-initiated data transfer jobs [Android's docs, not re-read today] | the same `WorkManager` work |
| iOS | open: a Notification Service Extension can't run a full TDLib; no TDLib client on iOS does it ([survey 04](../research/tdlib-survey/04-unigram-tdlib-contract.md) §2, options a and b) | `beginBackgroundTask` while an account has a reason; `BGProcessingTask` for media uploads (`SharedWakeupManager.swift:395-460, 559`) | CallKit and audio sessions, later | — |
| Desktop | none: the running process is the push | none: the app lives in the tray or menu bar | — | — |
| Web | Web Push through a service worker: open | the tab, while open | — | — |

- **Presence.** `online` follows the window or activity in front, for the account on display only (iOS:
  `shouldKeepOnlinePresence = primary && inForeground`, `SharedWakeupManager.swift:1167`).
- **Prerequisite for push:** the app's push credentials must be uploaded on my.telegram.org. Unverified that the page
  still offers it (survey 04 §2).
- **Where the code goes:**
  - The decisions are common code in `core:telegram`.
  - The OS hooks (the FCM service, the worker, background tasks) go in its platform source sets. FCM might sit in a
    module of its own so a build without Google services stays possible, as Telegram X's `google` flavour and HMS
    extension do.
  - Rendering notifications needs strings and avatars, so it belongs to a `feature:notifications` reading
    `core:telegram`'s notification view. Telegram's `SharedNotificationManager` sits in TelegramUI, not TelegramCore.

## 5. What it looks like in code

```kotlin
// core:telegram:api
interface ChatFolderRepository {
    val folders: StateFlow<ChatFolders?>
    suspend fun reorder(folderIds: List<Int>): Either<TelegramError, Unit>
}

// core:telegram
internal class DefaultChatFolderRepository(store: AccountStore, account: AccountContext, private val client: TdClient) :
    ChatFolderRepository {
    override val folders = store.state
        .map { it.folders }
        .distinctUntilChanged { old, new -> old === new }
        .map(::ChatFolders)
        .stateIn(account.scope, SharingStarted.Eagerly, ChatFolders(store.state.value.folders))

    override suspend fun reorder(folderIds: List<Int>) =
        client.sendCatching(ReorderChatFolders(chatFolderIds = folderIds, mainChatListPosition = 0)).map { }.mapLeft { it.toTelegramError() }
}

internal class ChatListFill(private val folders: ChatFolderRepository) : AccountUpdates {
    override fun start(scope: CoroutineScope, client: TdClient) { /* each uncounted list: LoadChats until 404 */ }
}

val telegramModule = module {
    scope(AccountScope) {
        scopedOf(::AccountStore) { bind<AccountUpdates>() }
        scopedOf(::DefaultChatFolderRepository) { bind<ChatFolderRepository>() }
        scopedOf(::ChatListFill) { bind<AccountUpdates>() }
    }
}
```

A feature's ViewModel takes `ChatFolderRepository`, and its tests take `FakeChatFolderRepository` from
`core:telegram:testing`.

## 6. The rules that would change

- **The data layer lives in one place.** Only `core:telegram` sees `io.xbot.tdlib.client.*`, and repositories live
  there. Features are `api` plus `impl`, with `domain` only for shared use cases. This replaces "a feature owns its
  entity".
- **One store per account**, plus a separate store only for high-churn data nothing needs in step.
- **Reads, operations, commands.** Reads are views (hot `StateFlow` for the first frame, flows by key otherwise).
  Managed operations decide from TDLib's state. Commands return `Either`.
- **Background work** goes through the account's activity reasons.

## 7. Moving there, each step green

1. `core:account` becomes `core:telegram`, with `:api` and `:testing` beside it.
2. `feature:chats:{domain,data}` move in: `ChatStore` becomes `AccountStore` and the repositories follow.
   `feature:chats` keeps `api` and `impl`.
3. Then connection, language, media (the Coil fetcher reads through a files repository) and auth.
4. Folders and badges on the new layer: the views and `ChatListFill`.
5. The online status ([online-status.md](../research/online-status.md)).
6. Push and background work, after the my.telegram.org check.

## 8. Open for the developer

1. **Approve `core:telegram`** in place of "a feature owns its entity".
2. **Names:** keep `XRepository` (Now in Android's), or Telegram's parts (`telegram.chats`, `telegram.folders`).
3. **FCM:** its own module, for builds without Google services, or inside `core:telegram`.
