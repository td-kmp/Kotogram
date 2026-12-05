# Stage 1 of `core:telegram`: accounts and TDLib instances

Read on 2026-12-05 from source:

- TelegramCore: `TelegramMessenger/Telegram-iOS` `4334a02`, 2026-11-30.
- Telegram Desktop: `telegramdesktop/tdesktop` `df09f14`, 2026-12-05.
- Telegram X: `TGX-Android/Telegram-X` `e220807`, 2026-12-03, plus [telegram-x-sessions.md](../telegram-x-sessions.md).
- TDLib 1.8.71: `tdlib/td` `fb93d53`, 2026-11-27. This is the commit td-pack's `v1.8.71` builds, and tdlib-kmp
  `1.8.71-1.0.0-alpha04` is built from td-pack.

Line numbers are those commits'. Kotogram's `core:account` was looked at only to compare.

## 1. Telegram for iOS (TelegramCore and TelegramUI)

- **The registry is a database.**
  - `AccountManager<TelegramAccountManagerTypes>` keeps `AccountRecord(id, attributes, temporarySessionId)`
    (`AccountManager/AccountRecord.swift`), a current record and a current auth record.
  - An id is a random 64-bit number (`generateAccountRecordId`).
  - The attributes carry:
    - the environment, test or production;
    - `sortOrder`, the order in the switcher;
    - `loggedOut`;
    - backup data;
    - support-user info (`Account/AccountManager.swift:17-84`).
- **A login lives in a temporary record.** A record made for a login carries the session's `temporarySessionId`. At the
  next start, `managedCleanupAccounts` deletes temporary records left by another session
  (`Account/AccountManager.swift:396-410`). An abandoned login leaves nothing behind.
- **Every account runs.**
  - `SharedAccountContextImpl` opens every record that isn't logged out with `accountWithId`
    (`TelegramUI/Sources/SharedAccountContext.swift:665-735`).
  - It keeps `(primary, accounts, currentAuth)`: the current record, all running accounts, and the account being signed
    in (`:215-218`).
  - Before an account counts as ready, it reads the limits, the app configuration, the colours and the user itself
    (`:740-770`).
  - On a switch, the old primary's caches are cleared (`:940-945`).
- **An account becomes authorized in place.** `currentAccount` watches the account's state view. When it turns from
  unauthorized to authorized, the account is reopened authorized (`Account/AccountManager.swift:299-368`).
- **Log out is a persisted mark, then a managed cleanup.**
  - `logoutFromAccount` adds `.loggedOut` to the record (`:370-394`).
  - `managedCleanupAccounts` sees the mark and opens the account as supplementary. It keeps the network up
    (`shouldBeServiceTaskMaster = .always`), sends `auth.logOut`, stores the server's `futureAuthToken`
    (`storeFutureLoginToken`), and only then deletes the record (`:504-552`).
  - `removeUnusedAccountDirectories` deletes every `account-*` directory no record names (`:468-502`).
  - A log out the app didn't finish resumes at the next start.
- **Limits:** 3 accounts, 4 with Premium (`AccountUtils/Sources/AccountUtils.swift:7-8`).

## 2. Telegram Desktop

- **The registry is in memory and saved by `Storage::Domain`.**
  - `Main::Domain` holds `_accounts`, each an index and a `Main::Account`, plus `_active` (`main/main_domain.cpp`).
  - `add(environment)` takes the lowest free index and copies the network configuration of an account in the same
    environment (`:343-390`).
- **An account and a session are two things.**
  - `Main::Account` always exists for its slot.
  - `Main::Session` exists only while signed in. It owns the data (`Data::Session`) and the API (`ApiWrap`).
  - `watchSession` follows the session: when it goes, the account's windows close, another account is activated, and
    `removeRedundantAccounts` drops every account without a session (`:416-445, 518-556`).
- **Adding reuses a free slot.** `addActivated` reuses an account without a session in the same environment once the
  limit is reached (`:392-414`).
- **Limits:** 3 accounts, plus one per Premium account, up to 6 (`main_domain.h:39-40`, `main_domain.cpp:630-637`).
- **The unread badge sums every account's sessions** (`Domain::unreadBadge`, `:298-333`).

## 3. Telegram X

From [telegram-x-sessions.md](../telegram-x-sessions.md):

- **One long-lived `Tdlib` per account, with a replaceable client.** It sends `setTdlibParameters` eagerly, without
  waiting for the state.
- **Idle accounts are paused**, their instance closed. Timeouts depend on use, from 5 s to 15 min, and are counted by
  references (UI, jobs, sync, notifications, calls).
- **Adding reuses an unauthorized slot.** An existing number switches to its account instead of signing in again.
- **Switching** goes only to an authorized account. The choice is persisted, with usage order.
- **Log out:**
  1. switch to the next account first;
  2. `LogOut` under a job reference;
  3. erase on `Closed`, keeping the slot;
  4. a background cleanup of logged-out accounts.

## 4. TDLib 1.8.71

- **Many instances share one receiver.** `ClientManager::create_client_id`, `send(client_id, request_id, request)`
  and one `receive(timeout)` for all (`td/telegram/Client.h`). There are no updates before the first request
  ([survey 04](../tdlib-survey/04-unigram-tdlib-contract.md) §1.1).
- **Before parameters.** An instance starts in `WaitParameters` (`Td.cpp`):
  - `setTdlibParameters` opens the database;
  - pre-initialization requests (`testNetwork`) run at once;
  - pre-authentication requests wait in `pending_preauthentication_requests_` and run after the database opens: options,
    `setNetworkType`, language packs, `processPushNotification`, proxies, `getCountries` (`:350-366`,
    `is_preauthentication_request`);
  - anything else fails with 400 "Initialization parameters are needed".
  - So `setOption` sent before the parameters is applied right after them, in order. Sending everything at once, as
    Telegram X does, is safe.
- **The parameters** (`td_api.tl`, `setTdlibParameters`):
  - the database and files directories;
  - the encryption key (an invalid one gives 401);
  - `use_file_database`, `use_chat_info_database` and `use_message_database` (each implies the one before);
  - secret chats;
  - `api_id` and `api_hash`, the device, system and app version, `use_test_dc`.
- **Ending an instance:**
  - `close` flushes and closes the databases and can be called before initialization;
  - `logOut` "closes the TDLib instance after a proper logout. Requires an available network connection. All local
    data will be destroyed";
  - `destroy` destroys local data without logging out, so the session stays in the account's active sessions.
  - All three end in `authorizationStateClosed`, after which a new instance is needed.
- **Future auth tokens.** After `auth.logOut` and after every sign-in, TDLib sets the option `authentication_token`
  (`AuthManager.cpp:1426-1436, 1552-1555`). `phoneNumberAuthenticationSettings.authentication_tokens` takes "up to 20
  authentication tokens, recently received in updateOption("authentication_token") in previously logged out sessions"
  (`td_api.tl:8315`). `logOut` destroys the instance's data, so the app has to keep them. This is TelegramCore's
  `storeFutureLoginToken`.

## 5. Kotogram now, for comparison

`core:account`'s `AccountManager`:

- **What it has:**
  - a DataStore registry of `AccountEntry(id, userId)`, the active id and the last id;
  - every account opened at start;
  - an unfinished sign-in dropped at start;
  - options sent, then parameters after `WaitTdlibParameters`;
  - a duplicate user switched to and logged out;
  - on a log out's `Closed`, its directory deleted and a new account opened when none is left;
  - a limit of 3.
- **What it lacks against the references:**
  - an authentication token kept for the next sign-in;
  - a sweep of directories no account names;
  - an account limit that follows Premium.
- **What can't be compared:** pausing idle accounts (Telegram X) against all accounts running (iOS, Desktop) is a choice.

## 6. What the stage builds (own design after iOS; no compatibility with the old layout)

The developer's answers on 2026-12-05:

- every account runs;
- the limit is iOS's: 3, or 4 when any account is Premium (`PeerInfoScreenSettingsActions.swift:225-247`);
- a log out switches away at once and finishes in the background;
- names and entities follow iOS, one class a file;
- nothing has to stay compatible.

**Persisted state: iOS's `AccountManager`.**

- `AccountRecordId` is a random 64-bit id, as `generateAccountRecordId`. Its directory is `account-<id>`.
- `AccountRecord` holds an id and `AccountRecordAttribute`s: `SortOrder`, `LoggedOut`.
- `AuthAccountRecord` is the one sign-in in progress (`createAuth` / `removeAuth`). It is persisted, so a sign-in
  resumes after a restart, as TDLib's own state does.
- `AccountRecords` holds the records, `currentId`, `currentAuth` and the stored login tokens.
- `AccountManager` keeps them in DataStore and changes them only in `transaction { }` through an
  `AccountManagerModifier`, as iOS's `transaction` and `AccountManagerModifier` do.

**Running accounts.**

- **`TdlibInstance`, own (iOS reopens Postbox and its network instead).**
  - It is one TDLib client per record, with its coroutine scope and its Koin `AccountScope`.
  - It starts every `ManagedOperation` before the first request, because `TdClient.updates` has no replay.
  - It then sends the instance options and `setTdlibParameters` at once: TDLib queues options until its parameters
    arrive (§4).
- **`TdlibInstances`** opens, closes and destroys instances.
- **`UnauthorizedAccount` and `Account`**, as iOS's two account classes.
  - An unauthorized account has its own `UnauthorizedAccountScope` for sign-in screens (iOS's
    `TelegramEngineUnauthorized`).
  - An `Account` exists once TDLib is `Ready` and `getMe` has answered, as iOS waits for an account's own peer.
- **`SharedAccountContext`, iOS's.**
  - It turns the records into `ActiveAccounts(primary, accounts, currentAuth)`.
  - It implements `AccountRepository` for features with iOS's names: `beginNewAuth`, `switchToAccount`,
    `logoutFromAccount`.
  - A finished sign-in goes through `switchToAuthorizedAccount`: a record with the next sort order, made current, with
    the auth removed (`Authorization.swift:18-39`).
  - A user who is already signed in in another account is switched to, and the new instance logs out (Telegram X).

**Managed operations, as iOS's.**

- `ManagedCleanupAccounts`: a `LoggedOut` record's instance logs out, waits for `Closed`, then the record and its
  directory go.
- `UnusedAccountDirectories`: at start, directories no record or auth names are deleted (iOS's
  `removeUnusedAccountDirectories`).
- `FutureLoginTokens`: TDLib's `authentication_token` goes into the stored tokens, the last 20 (iOS's
  `storeFutureLoginToken`).

**Errors.** `TelegramError` (api) is parsed in one place from TDLib's `error`:

- 401 is `Unauthorized`;
- 404 is `NotFound`;
- 406 is `Silent` ("must not be displayed");
- 429 with "Too Many Requests: retry after N" is `TooManyRequests` (`Global::get_retry_after`);
- anything else is `Request(code, message)`;
- `Unavailable` covers a TDLib that is gone.

**Database key.** One device key, as iOS's `deviceSpecificEncryptionParameters` (`BuildConfig.m:368-417`):

- Android wraps it with the Keystore;
- iOS and the desktop keep it in a file in the app's private directory, as iOS does;
- the web has none.

**Not in this stage:** sign-in screens' repositories (stage 2), the account's store (with chats), and pausing idle
accounts.
