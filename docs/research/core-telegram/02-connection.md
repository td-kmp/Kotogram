# Stage 2 of `core:telegram`: connection and online presence

Read on 2026-12-05 from the commits [stage 1](01-accounts.md) names. Also read: Telegram for macOS,
`TelegramMessenger/telegram-macos` `048f6f1`, 2026-12-05. It is built on the same TelegramCore as iOS, with its own app
layer.

Line numbers are those commits'. Kotogram's `feature:connection` was looked at only to compare.

## 1. Telegram for iOS (TelegramCore and TelegramUI)

- **The connection status belongs to the account; no engine part holds it.**
  - `Network.connectionStatus` is a `ConnectionStatus`: `waitingForNetwork`, `connecting(proxyAddress,
    proxyHasConnectionIssues)`, `updating(proxyAddress)` or `online(proxyAddress)`
    (`TelegramCore/Sources/Network/Network.swift:15-20`). It starts as `waitingForNetwork` (`:782, 1920`).
  - The main session's delegate maps the engine's state onto it (`:526-549`):
    - no network is waiting;
    - not connected is connecting;
    - a connection context being updated, or service tasks, is updating;
    - anything else is online.
  - `Account.networkState` is an `AccountNetworkState` (`Account/Account.swift:991-996`). It adds the state manager's
    catch-up: while the chat list catches up, online shows as updating (`:1454-1485`). The chat list's title reads
    it.
  - `TelegramEngine`'s parts include no network part (`TelegramEngine/TelegramEngine.swift:12-104`).
- **The network type is TelegramCore's own.** It reads it through the `Reachability` submodule.
  - `NetworkType` is none, Wi-Fi, or cellular with its radio generation (`Network/NetworkType.swift:37-44`). macOS
    counts cellular as Wi-Fi.
  - The monitor reports a type only when it changes (`:80-143`).
  - `Account.networkType` carries it (`Account/Account.swift:1321-1324, 1504`).
- **Online presence is a flag the app sets on each account.**
  - While `shouldKeepOnlinePresence` holds, `AccountPresenceManager` sends `account.updateStatus(offline: false)` and
    repeats it every 30 s. When the flag drops, it sends `offline: true` (`State/ManagedAccountPresence.swift`, wired at
    `Account.swift:1412-1416`).
  - TelegramUI's `SharedWakeupManager` sets the flags of every running account (`SharedWakeupManager.swift:1152-1170`):
    - `shouldKeepOnlinePresence` to `primary && inForeground`;
    - `applicationInForeground` to `inForeground`;
    - the connection (`shouldBeServiceTaskMaster`) to `.always` for the primary in the foreground or an account with
      background tasks (pending messages, downloads, calls, location), and `.never` for the rest.
  - In the background with no tasks, every account drops all of them (`:1210-1216`).
  - The sign-in's unauthorized account keeps its connection while the app is in the foreground and drops it in the
    background (`TelegramUI/Sources/ApplicationContext.swift:67-73`).
- **The app gives the foreground.**
  - `AppDelegate` sets `isInForegroundPromise` when the app becomes active or enters the foreground. It clears it when
    the app enters the background (`TelegramUI/Sources/AppDelegate.swift:243, 1712-1716, 2188, 2216, 2247`).
  - It passes it as `TelegramApplicationBindings.applicationInForeground` (`AccountContext/Sources/AccountContext.swift:41-53`,
    `AppDelegate.swift:905`), and the wakeup manager reads it (`:1300-1311`).
- **Proxies are app-wide**, kept in the account manager's shared data (`Settings/ProxySettings.swift:7-11`).

## 2. Telegram for macOS

- Every account keeps its connection, always (`Telegram-Mac/account/SharedWakeupManager.swift:188-190`).
- Presence is `primary && inForeground`, as on iOS (`:195`).
- Its foreground is computed every 5 s (`Telegram-Mac/app/AppDelegate.swift:1746, 1765-1771`). It holds when all of
  these hold:
  - the app is active, running and not hidden;
  - the system isn't asleep;
  - neither the screen nor the passcode is locked;
  - the system has been idle for less than 30 s.

## 3. Telegram Desktop

- A session is online when both hold (`api/api_updates.cpp:1077-1103`):
  - the active window shows it (`core/application.cpp`, `Application::hasActiveWindow`);
  - the user gave input within `offlineIdleTimeout`.
- `account.updateStatus` repeats every `onlineUpdatePeriod` (`:1104-1143`). The defaults are 120 s and 30 s
  (`mtproto/mtproto_config.h:20-22`), and the server's config overrides them.
- The connection widget adds delays of its own (`window/window_connecting_widget.cpp:31-34`):
  - it hides "connecting" for the first 3 s;
  - it waits 1 s before it shows a state;
  - it keeps "waiting for network" up for at least 4 s.

## 4. Telegram X

- **Only the account on screen is online, and only while the activity is resumed.**
  - `BaseActivity` sets its account's `online` on resume and clears it on pause (`BaseActivity.java:1138, 1187,
    1220-1224`).
  - A switch moves `online` to the new account (`:345-356`). That includes an account being added: the old one goes
    offline.
- A new client gets `online` (`telegram/Tdlib.java:285-288`) and the network type (`TdlibManager.java:573-581`) before
  its first request.
- `WatchDog` reads the connectivity and sends one network type to every client (`core/WatchDog.java:443-476`,
  `TdlibManager.java:750-757`): roaming, Wi-Fi or Ethernet, mobile, other, or none.
- **Back from the background:**
  - 300 ms after the app comes to the front, `WatchDog` reads the connectivity again (`WatchDog.java:196-221`).
  - A client that isn't connected gets the network type again, which makes TDLib reconnect at once
    (`TdlibManager.java:779-784`, `Tdlib.java:6514-6518`).
  - A client that loses its connection in the background triggers the same read (`Tdlib.java:9108-9111`).
- Proxies are the app's settings. Each client gets the chosen one (`Tdlib.java:6361-6367`).

## 5. TDLib 1.8.71

- **`connectionState`** is TDLib's own: waiting for network, connecting to proxy, connecting, updating, or ready
  (`td/telegram/StateManager.cpp:84-97`).
  - Updating means the client is fetching what it missed.
  - A change goes out after 50 ms when it moves up and 300 ms when it moves down. The first state goes out at once
    (`StateManager.h:74-75`, `StateManager.cpp:141-174`).
- **The network type:** `setNetworkType` reaches `StateManager::on_network` (`Requests.cpp:3163`).
  - Every call raises the network generation and reopens the connections, even when the type is the same
    (`StateManager.cpp:33-48`). td_api.tl: "must be called whenever the network is changed, even if the network type
    remains the same".
  - When no type has been set 1 s after start, TDLib assumes "other" (`StateManager.cpp:125-130`). It then never says
    "waiting for network".
- **`online` does two jobs.**
  - **Presence.** It sends `account.updateStatus(!online)` and repeats it every `online_update_period_ms` while online,
    210 s by default (`OnlineManager.cpp:93-113`, `OptionManager.cpp:1040-1051`). An unauthorized client sends
    nothing (`OnlineManager.cpp:94`).
  - **The connection.**
    - While online, a session pings by round-trip time and drops a dead connection within seconds. While offline, it
      pings every 30 to 60 s and waits up to 135 s (`mtproto/SessionConnection.h:149-163`,
      `net/Session.cpp:352-366`).
    - Reconnects back off up to 300 s on Android and iOS and up to 16 s elsewhere. Going online clears the backoff
      (`net/ConnectionCreator.h:112-117`, `ConnectionCreator.cpp:558`).
    - Periodic data reloads run only while online (`UpdatesManager.cpp:2424-2428`).
    - A client that is logging out keeps its connection eager anyway (`Session.cpp:354`).
  - TDLib therefore can't keep an account's connection eager without also showing it as online. iOS can, with two
    separate flags.
- TDLib drops the server's `offline_idle_timeout_ms` (`ConfigManager.cpp:1292`), so any idle timeout has to be the
  client's own.
- Proxies are per client (`addProxy`, `enableProxy`, …) and stay in the client's database.
- The published `TdClient` has a flow of `authorizationState` but none of `connectionState`. Its updates aren't
  replayed, so something must collect `updateConnectionState` before the client's first request.

## 6. Kotogram now, for comparison

- `feature:connection:{domain,data,impl}`, built 2026-11-13 ([online-status.md](../online-status.md)):
  - `setInForeground`, fed by a composable at the root of `App()`;
  - `online` for the account on screen, preferring the sign-in;
  - the network type for each instance, sent again at the front to an instance that isn't ready;
  - platform network monitors;
  - the chat list's connection state.
- `core:platform:{macos,windows,linux}` are Kotlin/Native network monitors, loaded on the desktop through
  NucleusNativeAccess.

## 7. What the stage builds (built on 2026-12-05 as proposed, with the answers of §8)

**From the app: `ApplicationBindings`**, iOS's `TelegramApplicationBindings`. It lives in `core:telegram:api` and holds
`applicationInForeground`. The app builds it and passes it to `initKoin`. Each platform reads the foreground as its
official client does:

| Platform | Where | Foreground means |
|---|---|---|
| Android | `android-app` | the activity is resumed (Telegram X) |
| iOS | `shared`'s iosMain (the SwiftUI app has no Kotlin module) | the app is in the foreground (iOS's `AppDelegate`) |
| Desktop | `jvm-app` | the window is active (Desktop, macOS); idle: §8 |
| Web | `web-app` | the window has focus (Web A) |

**In `core:telegram:impl`, after iOS:**

- **`SharedWakeupManager`.** It reads the running instances from `SharedAccountContext` and decides each instance's
  `online`:
  - an account: `primary && applicationInForeground`;
  - the sign-in: `applicationInForeground`. Only the connection changes, since TDLib sends no presence before
    authorization.
  - Background tasks (sending, downloads, calls) join it in their stages.
- **`AccountPresenceManager`**, a `ManagedOperation` of every instance. It sets TDLib's `online`: the first value goes
  with the instance's options, then every change follows.
- **`NetworkTypeManager`**, iOS's `NetworkTypeManagerImpl`. It is one flow of TDLib's `NetworkType`, read from each
  platform's monitor:
  - Android: `ConnectivityManager`'s default network callback;
  - iOS: `nw_path_monitor`;
  - desktop: `core:platform:*`, which stays a module of its own, as iOS's `Reachability` submodule is;
  - web: `navigator.onLine`.

  It maps the network as Telegram X does: roaming, Wi-Fi or Ethernet, mobile, other, none.
- **`ManagedNetworkType`**, a `ManagedOperation` of every instance. It sends the type:
  - before the instance's first request (Telegram X's `modifyClient`);
  - on every change (TDLib's rule);
  - once more when the app comes to the front and the instance isn't ready (Telegram X). This is what lifts
    Android's background socket cut: the backoff of an account that isn't online is otherwise up to 300 s
    ([online-status.md](../online-status.md)).
- **`NetworkRepository`** in `core:telegram:api`, bound in `AccountScope`. It exposes `networkState: StateFlow<…>` of
  TDLib's `ConnectionState`, iOS's `Account.networkState`. A `ManagedOperation` collects it before the instance's first
  request.

**Removed:**

- `feature:connection:*`;
- `ConnectionEffect` in `App()`;
- `ChatListViewModel`'s old `ConnectionStateRepository`, which `NetworkRepository` replaces.

**Not in this stage:**

- background tasks and the connection they keep (with sending, downloads, calls, push);
- network statistics;
- auto-download by network type (with files);
- proxies, unless §8 says otherwise.

## 8. The developer's answers (2026-12-05)

1. **While another account signs in:** as iOS. The primary stays online. The sign-in gets `online` only for its
   connection.
2. **Idle on the desktop:** yes. After 30 s without input the account goes offline, even with the window active, as in
   Telegram Desktop and Telegram for macOS.
3. **Proxies:** in this stage. One list for the whole app, applied to every TDLib instance (§9). Their screen comes
   with the features, after `core:telegram`.
4. **Names:** iOS's, `NetworkRepository.networkState`.

## 9. Proxies

- **Telegram for iOS (and macOS, on the same TelegramCore).**
  - `ProxySettings(enabled, servers, activeServer, useForCalls)` is app-wide, kept in the account manager's shared data
    (`SyncCore/SyncCore_ProxySettings.swift:79-134`, `Settings/ProxySettings.swift:7-11`).
  - A server is a host, a port and a connection: SOCKS5 with an optional login, MTProto with a secret, or web with a
    secret and a path (`:1-60`).
  - `effectiveActiveServer` is the active server when proxies are enabled, and none otherwise (`:129-134`).
  - Every account and every unauthorized account follows it (`Account/Account.swift:238-248, 1642-1651`). The network
    starts with it, so the first connection already uses it (`Network/Network.swift:583-584, 633`).
  - `ProxyServersStatuses` pings each server of the list for the settings screen: checking, not available, or
    available with the round-trip time (`Network/ProxyServersStatuses.swift`).
- **Telegram Desktop.**
  - The app's settings hold:
    - a list and the selected proxy;
    - system, enabled or disabled;
    - use for calls;
    - try IPv6;
    - rotation: switch to another proxy after 5 to 60 s without a connection, 10 by default
      (`core/core_settings_proxy.h:16-67`, `core/proxy_rotation_manager.cpp`).
- **Telegram X.**
  - The app's settings hold:
    - a list and the current proxy;
    - flags: enabled, use for calls, show errors, switch automatically, and allow a direct connection when switching
      (`unsorted/Settings.java:4690-4717`).
  - Each client gets the effective proxy with `addProxy(proxy, enable = true)`, or `disableProxy` when there is none
    (`telegram/Tdlib.java:6355-6373`).
  - It removes every other proxy from the client's list (`:6375-6395`).
  - It pings a proxy through `pingProxy` and keeps the results (`:6419-6470`).
  - A route selector switches proxies when the connection hangs (`:9150-9200`).
  - It ignores TDLib's web proxy carriers (`:10632-10635`).
- **TDLib 1.8.71.**
  - Proxies are per client and kept in its database:
    - `addProxy`, `editProxy`, `enableProxy`, `disableProxy`, `removeProxy` and `getProxies` (td_api.tl:18468-18487);
    - no update announces a change of the list.
  - `addProxy` reuses an identical proxy already in the list (`net/ConnectionCreator.cpp:190-195`). Every one of
    these requests can be called before authorization. `pingProxy` measures the round trip through a proxy, or with
    no proxy when given null.
  - The web build has no proxies at all: `addProxy` answers "unsupported for the platform" (`:185-187`).
  - **Web proxies are new** (`proxyTypeWeb`, td_api.tl:11319-11324). The traffic goes through an HTTPS relay page that
    the app loads in a hidden web view, the carrier (`updateWebProxyCarrierOpened`, `…Data`, `…Closed`,
    `processWebProxyCarrierMessage`). An app that can't open one reports `webProxyCarrierErrorUnsupported`, and TDLib
    then stops asking (td_api.tl:11366-11368).
- **Kotogram has no proxies yet.**

The developer's answers on proxies (2026-12-05):

- **Web proxies:** on Android and iOS, through a hidden web view. Not on the desktop, which has no WebView, and not on
  the web, whose TDLib has no proxies.
- **Switching:** by hand, as iOS. No rotation for now.

## 10. Web proxies (the carrier)

Read from TDLib (`td/telegram/net/WebProxyManager.cpp`) and from the relay's own documents,
`telegramdesktop/tproxy-server` `c8adb8b`, 2026-09-29: `PROTOCOL.md`, `ANDROID.md`, `IOS.md`. Telegram for iOS has its
own transport (`submodules/WebProxyTransport`).

- **TDLib does the protocol; the app only hosts the page.**
  - TDLib frames the streams itself (OPEN, DATA, WINDOW, PING, HELLO, …).
  - It asks for a carrier with `updateWebProxyCarrierOpened`. The URL is
    `https://H/<path>/?bridge=<capability>#android=<nonce>`: the relay's injected-bridge mode, which every client uses
    (`WebProxyManager.cpp:512-552`).
  - The page posts `{"t":"tproxy-android-init","v":1,"nonce":…}` first (`:681-715`). TDLib's bytes then go to the page
    as `ArrayBuffer`s.
- **One carrier per TDLib instance.** Each `Td` has its own `WebProxyManager` (`Td.cpp:462`). Kotogram runs every
  account, so a web proxy means one hidden web view per running instance.
  - The relay's documents ask for one carrier per process (`IOS.md`, "Lifecycle limitation"). TDLib's design rules
    that out.
- **The app's errors steer TDLib** (`:598-679`):
  - `Unsupported`: it stops until the proxy is enabled again, and fails the connections at once.
  - `Paused`: it asks again after 30 s or at the next `setNetworkType`, which reopens the carrier at once
    (`:320-330`). `ManagedNetworkType` already sends the type again at the front to an instance that isn't ready.
  - `Refused`: for a temporary carrier (`pingProxy`, `testProxy`).
  - Other failures (load failed, terminated) are retried after 2 to 30 s.
- **Android** (`ANDROID.md`; the official app's proof of concept):
  - The web view is private, unattached and foreground-only. No foreground service is used; Android may throttle or
    kill it in the background.
  - The bridge is androidx.webkit's `WebViewCompat.addWebMessageListener`:
    - one exact `https://H` rule;
    - main-frame messages only;
    - binary through `WEB_MESSAGE_ARRAY_BUFFER`.
  - A document-start script (`addDocumentStartJavaScript`) adds its own CSP before the provider's code, and shims for
    storage, workers, cookies, dialogs and devices.
  - The settings:
    - no storage, cache, files, mixed content, images, geolocation or windows;
    - Safe Browsing on;
    - every permission denied;
    - navigation only to the one bridge URL;
    - other hosts' requests intercepted to an empty failure;
    - a disposable profile where the WebView offers one.
  - Missing `WEB_MESSAGE_LISTENER`, `WEB_MESSAGE_ARRAY_BUFFER` or `DOCUMENT_START_SCRIPT` fails closed.
- **iOS** (`IOS.md`, `WebProxyTransport/CLAUDE.md`):
  - A `WKWebView` with its own configuration and a nonpersistent data store.
  - Two document-start scripts:
    - the profile (CSP and shims) in every frame;
    - the bridge shim in the main frame only.
  - The navigation delegate allows only the bridge URL; system TLS; a terminated web content process is a failure.
  - The view must sit in the app's view hierarchy, or WebKit throttles the long poll. It is 1 pt, non-interactive, at
    alpha 0.01 (`TelegramUI/Sources/WebProxyCarrierWindowHost.swift`).
  - Foreground only.
- **Both** skip web proxies in availability checks (inactive rows say "not tested"), rotation and calls.
- **The URL, capability and nonce are never logged or shown.**

The developer's answers on the carrier (2026-12-05, night):

- **One web view per TDLib instance**, as TDLib requires.
- **Checked by its plumbing only.** No relay to test against yet.
- **The web views live in the shell, not in `core:telegram`.**
  - The references keep their carrier in their network layer:
    - iOS's `submodules/WebProxyTransport`;
    - Android's `WebProxyTransport.java` in `org.telegram.messenger`;
    - Desktop's `mtproto/web_proxy/web_proxy_webview.cpp`.
  - There the carrier replaces a socket the client owns. Kotogram's TDLib owns the protocol and only asks for a page.
    That page is the shell's work, as iOS's `TelegramUI` hosts the view.
  - `core:telegram` keeps the TDLib side: `ManagedWebProxyCarriers`, which refuses a ping's carrier, refuses with no
    host, pauses in the background, keeps the order, and reports errors.
  - `shared` implements `WebProxyCarrierHost`, handed over in `ApplicationBindings`:
    - Android: `android.webkit.WebView` with androidx.webkit;
    - iOS: `WKWebView` in the Compose root view;
    - desktop: Nucleus's `composewebview`.
- **The desktop takes part.** Kotogram's earlier "no WebView on the desktop" came from calf-webview needing AWT.
  - Nucleus has its own `composewebview` 1.0.3: native WKWebView, WebView2 or WebKitGTK, built on
    `decorated-window-tao`, no AWT.
  - Telegram Desktop carries web proxies in a hidden web view window
    (`mtproto/web_proxy/web_proxy_webview.cpp:131-142`).

**Checked on this Mac (2026-12-05):**

- **`composewebview`'s `initScript`** runs at document start, in the page's own world, before the page's scripts:
  - `document.scripts.length` was 0 and `readyState` `loading`;
  - the page's script saw the script's marker;
  - a CSP meta it inserted blocked a later `fetch` to another origin with a `connect-src` violation.
- **The library runs** with Nucleus 3.0.0-dev and CMP 1.13.
- **The desktop carrier, end to end on `https://example.com`** standing in for a relay page:
  - the policy and `TelegramWebProxy` were in place;
  - the page's text and bytes reached Kotlin in order;
  - Kotlin's bytes reached the page's `onmessage` as `ArrayBuffer`s in order;
  - the close message went out, and the view went 205 ms later.
- **Android and iOS** compile. Nothing ran on a device; a whole connection needs a relay.

**What `composewebview` 1.0.3 imposes on the desktop:**

- It reads the page's messages by polling every 50 ms (`WebViewDesktopKt`, `ActualWebView`), so data from the relay to
  TDLib waits up to 50 ms. Each poll drains the whole queue, so throughput doesn't suffer. An event-driven IPC
  callback would be a request to Nucleus.
- The first load reaches the request interceptor twice and is flagged as a redirect, so only the bridge address
  decides (a `Workaround:` in `DesktopWebProxyCarrierPage`).
- It parses the page's messages as its own bridge's JSON (`methodName`, `params`), so the bridge speaks that format
  through `window.ipc`.

**iOS's carrier is one class, as Telegram for iOS's `WebProxyWebViewCarrier`** (`NSObject` with its WebKit delegates).
A thin `IosWebProxyCarrierPage` wraps it, because Kotlin/Native can't give a Kotlin class both an Objective-C
superclass and a Kotlin interface:

- the backend rejects it, with no flag (`SpecialBackendChecksTraversal.kt:290-298` on Kotlin's main);
- an interface extending `ObjCProtocol` is rejected as well (`:274-276`);
- the issue has been open since 2019 ([kotlin-native#2725](https://github.com/JetBrains/kotlin-native/issues/2725)).

Only Swift classes can implement Kotlin interfaces. The developer chose the wrapper over a carrier written in Swift or
a page made of closures (2026-12-05).

