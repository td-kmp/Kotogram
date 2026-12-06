# Stage 9 of `core:telegram`: notifications and push

Read on 2026-12-06:

- Telegram for iOS `4334a02` (2026-11-30);
- Telegram Desktop `df09f14` (2026-12-05);
- Telegram X `e220807` (2026-12-03);
- Unigram, now `TelegramMessenger/Unigram`, `2c9ea0c` (2026-12-03), its notification service and app only;
- Telegram for macOS, `TelegramMessenger/telegram-macos`, through GitHub's code search only;
- TDLib 1.8.71 `fb93d53`.

Line numbers are those commits'. The earlier survey of push for third-party apps is
[tdlib-survey/04](../tdlib-survey/04-unigram-tdlib-contract.md) §2. [U] marks what wasn't checked, [I] what is
inferred from source and not run.

## 1. Telegram for iOS

- **The token, per account** (`TelegramEngine.AccountData`, `RegisterNotificationToken.swift`):
  - `registerNotificationToken(token, type, sandbox, otherAccountUserIds, excludeMutedChats)`: `.aps(encrypt:)` or
    `.voip`, sent with the account's master notification key as the secret (`:25-44`);
  - the server's `TOKEN_WAS_INVALIDATED` answers `false` (`:48-53`);
  - `unregisterNotificationToken` (`:12-23`).
- **Which accounts get pushes** is TelegramUI's, not TelegramCore's: `SharedAccountContext.updateNotificationTokensRegistration`
  (`SharedAccountContext.swift:1941-2072`):
  - it combines the APNs token, the active accounts and the in-app settings;
  - every account registers with the other accounts' user ids of its environment, production or test (`:1975-1993`);
  - with "Notifications from all accounts" off, only the primary registers; the others unregister (`:1981-2017`);
  - APNs goes encrypted, VoIP too, `sandbox` in debug builds (`:1942-1947, 2018-2033`);
  - a rejected token makes the app ask APNs for a new one (`:2062-2070`, `AppDelegate.swift:3378-3380`).
- **The tokens come from the app delegate:** permission, then `registerForRemoteNotifications` (`AppDelegate.swift:3396-3460`),
  the token in `didRegisterForRemoteNotificationsWithDeviceToken` (`:2279`), PushKit's VoIP token for calls (`:1102, 2354-2359`).
- **A push is drawn by the Notification Service Extension** (`Telegram/NotificationService`), a process of its own:
  - it opens the account's database from the app group, decrypts `p` with the key whose id the payload names
    (`NotificationService.swift:871-1003`), reads `msg_id`, `from_id`, `chat_id`, `channel_id` (`:1060-1080`);
  - it polls the difference or the channel to fetch the message (`:2024-2032`), loads avatars and media, and builds a
    communication notification;
  - with several accounts signed in, the notification names the account it was sent to (`NotificationRecipientAccount.swift:14-28`).
- **While the app runs:**
  - TelegramCore gives the messages that should notify: `AccountStateManager.notificationMessages` (`:279, 1243`), decided
    by `messagesForNotification` from the chat's and the global settings (`:2126`);
  - TelegramUI shows an in-app banner unless that chat is on screen, with sound and vibration by the in-app settings
    (`ApplicationContext.swift:303-431`);
  - `SharedNotificationManager` takes pushes that arrive while the app runs, and the call's notification
    (`SharedNotificationManager.swift:160-168, 415-481`).
- **Telegram for macOS uses no APNs.** Its code has no `registerForRemoteNotifications` and no
  `didRegisterForRemoteNotificationsWithDeviceToken`; `registerNotificationToken` appears only in a script that lists
  TelegramCore's API (`tools/loom-telegram-gen/classification.py:140`). It notifies locally from TelegramCore's
  `notificationMessages` while it runs (`Telegram-Mac/account/SharedNotificationManager.swift`,
  `Telegram-Mac/utils/UNUserNotifications.swift`).
- **The app's own settings** (`InAppNotificationSettings.swift:31-43`): sounds, vibration, previews, the name on the lock
  screen, "notifications from all accounts" (on by default), the badge's style.
- **Notification settings, the account's** (`TelegramEngine.Peers`, `TelegramEnginePeers.swift`):
  - a chat or topic: mute (`togglePeerMuted`, `updatePeerMuteSetting`), previews, sound, stories' mute and sound, removing
    custom settings (`:436-504`);
  - the exceptions (`notificationExceptionsList`, `:888`), a forum's topic exceptions (`:1497`);
  - the cloud sounds: list, save, upload, delete (`:1328-1350`);
  - reset all (`:1396`);
  - per scope (private chats, groups, channels), reactions and "contact joined" are `GlobalNotificationSettings`, changed with
    `updateGlobalNotificationSettingsInteractively` (`SyncCore_GlobalNotificationSettings.swift:3-46`,
    `ManagedGlobalNotificationSettings.swift:8`).

## 2. Telegram Desktop

- **No push.** It never registers a device: GitHub's code search finds `registerDevice` only in its TL scheme and a test.
  The running app is the push: it notifies from the updates of every account.
- **What notifies** (`window/notifications_manager.cpp:363-440`): nothing from a muted chat or sender, nothing from another
  account with "notify from all accounts" off, sound unless the message, the chat or the settings are silent.
- **When** (`:485-560`, constants `:64-73`): after 100 ms, 500 ms for forwards, and up to 1 s more while an album's
  other parts arrive.

- **Unigram, TDLib's Windows client, doesn't use Windows' push either:**
  - no `RegisterDevice` and no push channel; it notifies from TDLib's notification API while running, and starts with
    Windows (`windows.startupTask`, `Telegram.Msix/Package.appxmanifest:39`);
  - its "pushed already by WNS" comments are left from its UWP days (`Services/NotificationsService.cs:470-478`). A packaged
    desktop app lost UWP's background activation (`App.xaml.cs:110-114`).

## 3. Telegram X

- **The token** (`service/PushHandler.kt:13-20`): FCM's new token goes to every account (`TdlibManager.setDeviceToken`,
  `TdlibManager.java:1754-1843`).
- **Registering** (`Tdlib.java:663-707`):
  - `registerDevice(deviceTokenFirebaseCloudMessaging(token, encrypt = true), otherUserIds)`, the other ids from accounts of
    the same mode, test or production;
  - the answer's receiver id is stored against the account; a failure retries after the flood wait, with TDLib's `setAlarm`;
  - an account missing from the other ids is only marked unregistered locally; the server isn't told
    (`TdlibManager.java:1421-1432`).
- **A push** (`push/DefaultFirebaseMessagingService.kt:14-57`, `service/PushProcessor.java`):
  - the payload is FCM's data plus `google.sent_time` and the notification's sound;
  - `getPushReceiverId`, run synchronously without an instance, picks the account; an unknown receiver goes to every
    account (`:63-78`);
  - under a wake lock, `processPushNotification` on that account's TDLib, then it waits until TDLib has sent the
    notifications (`updateHavePendingNotifications`, `Tdlib.java:6730-6780, 7526-7540`);
  - 401 waits for the log out; another error syncs the account fully;
  - after 7 s it tries a foreground service; if that's not allowed, it shows "You may have new messages" and schedules a
    sync (`PushProcessor.java:171, 255-293`);
  - FCM's `onDeletedMessages` syncs every account.
- **Notifications are TDLib's notification API** (`TdlibNotificationManager.java:3112-3133`):
  - `notification_group_count_max` 25, `notification_group_size_max` 7 on Android 11+ and 10 below (`Tdlib.java:6030-6042`);
  - Android's channels per account and scope, with Telegram X's own sound, vibration, LED and priority per scope or chat
    (`TdlibNotificationManager.java:857-1290`, `TdlibNotificationChannelGroup.java`);
  - a dismissed notification is `removeNotification` or `removeNotificationGroup` (`TdlibNotificationHelper.java:125, 634`).

## 4. TDLib 1.8.71

- **Registering** (`td_api.tl:9506-9556, 17608`): `registerDevice(device_token, other_user_ids)` answers the push receiver
  id.
  - FCM, VoIP and Huawei tokens can be encrypted; TDLib makes and keeps the key (`DeviceTokenManager.cpp:143-190, 282`).
    An APNs token is never encrypted.
  - An empty token unregisters (`:256-258`).
  - Windows has its own: `deviceTokenWindowsPush(access_token)` for WNS, never encrypted (`td_api.tl:9520-9521`,
    `DeviceTokenManager.cpp:182-184`).
  - The server needs the app's push credentials uploaded on my.telegram.org (`td_api.tl:9506-9507`).
- **A push** (`td_api.tl:17613-17617`, `NotificationManager.cpp:2746-2815, 3046-3075, 3957-4003`):
  - `getPushReceiverId(payload)` runs synchronously and reads the receiver from `p` or `user_id`;
  - `processPushNotification(payload)` decrypts with the key of that receiver, then reads FCM's shape: `data`, `loc_key`,
    `loc_args`, `custom`, `google.sent_time`. APNs' `aps.alert.loc-key` isn't that shape [I];
  - it answers once the notification is sent, or 406 when the server must be asked.
- **The notification API** (`td_api.tl:9963-10022, 11975-11996, 13606-13616`):
  - off by default: `notification_group_count_max` is 0 (`NotificationManager.h:139-140`);
  - `updateActiveNotifications` once at start with what earlier launches showed (with the message database),
    `updateNotificationGroup` with added and removed notifications, the chat whose settings and the sound to use,
    `updateNotification` for a changed one;
  - group types: messages, mentions, a secret chat, calls;
  - TDLib applies mute settings, removes what was read, and delays a notification while another client of the account is
    online (`NotificationManager.cpp:850-870`);
  - `updateHavePendingNotifications` tells when the process may stop;
  - `removeNotification`, `removeNotificationGroup` when the user dismisses.
- **Notification settings** (`td_api.tl:2934-2993, 11846, 11969-11972, 14351, 15224, 15392-15423`):
  - a chat's `chatNotificationSettings` and a forum topic's: `setChatNotificationSettings`,
    `setForumTopicNotificationSettings`;
  - a scope's `scopeNotificationSettings` (private, groups, channels): `getScopeNotificationSettings`,
    `setScopeNotificationSettings`, `updateScopeNotificationSettings`;
  - reactions: `setReactionNotificationSettings`, `updateReactionNotificationSettings`;
  - exceptions: `getChatNotificationSettingsExceptions`;
  - cloud sounds: `getSavedNotificationSounds`, `addSavedNotificationSound`, `removeSavedNotificationSound`,
    `updateSavedNotificationSounds`;
  - `resetAllNotificationSettings`.
- **One process per database.** TDLib locks its files: a second process gets "already in use; check for another program
  instance running" (`tdutils/td/utils/port/FileFd.cpp:503-504`). So an iOS extension can't open the app's TDLib while
  the app holds it.

## 5. Kotogram now, for comparison

- `AccountStore` keeps the scopes' settings (`NotificationSettingsReducer`) and each chat's (`ChatsReducer`).
- No `registerDevice`, no push, no notification API: the group count is TDLib's 0, so no notification update comes.
- Stage 7's Android notification for transfers lives in `shared` (`background/BackgroundNotifications`).
  `POST_NOTIFICATIONS` isn't asked for.
- The message database is on (`InitializationArguments.kt:25`), so `updateActiveNotifications` would come.

## 6. What maps to what

| iOS | Telegram X | TDLib | Kotogram |
|---|---|---|---|
| `registerNotificationToken` per account | `RegisterDevice` per account | `registerDevice` | — |
| `updateNotificationTokensRegistration` (TelegramUI) | `dispatchDeviceToken` | other user ids | — |
| the extension decrypts and polls | `PushProcessor` | `getPushReceiverId`, `processPushNotification` | — |
| `notificationMessages`, `messagesForNotification` | the notification API | `updateNotificationGroup` and kin | — |
| in-app banners, `SharedNotificationManager` (TelegramUI) | `TdlibNotificationManager` | — | — |
| `TelegramEngine.Peers` notification settings, global settings | `TdlibNotificationSettings`, own per-scope extras | `set…NotificationSettings`, sounds, exceptions | the store reads them |

## 7. What the stage builds (built on 2026-12-06 with the answers of §9)

- **`core:telegram:api`:**
  - `notifications.NotificationRepository` (`AccountScope`): TDLib's active notification groups as `ActiveNotifications`,
    with the ids `updateActiveNotifications` restored from an earlier launch, and `removeNotification`,
    `removeNotificationGroup`;
  - `notifications.PushNotificationRepository` (root): `processPushNotification(payload)`;
  - `notifications.InAppNotificationSettingsRepository` (root) with iOS's `InAppNotificationSettings`, only
    `displayNotificationsFromAllAccounts` so far, on by default;
  - `peers.NotificationSettingsRepository` (`AccountScope`): the scopes', reactions' and saved sounds' settings from the
    store, and TDLib's requests for a chat, a forum topic, a scope and reactions, the exceptions, the cloud sounds, the
    reset;
  - `ApplicationBindings.notificationToken`: the shell's push token, none yet.
- **`core:telegram:impl`:**
  - `AccountStore` folds the notification updates (`NotificationsReducer`), the reactions' settings and the saved
    sounds;
  - `NotificationOptions` turns TDLib's notification API on: 25 groups of 10, Telegram X's numbers;
  - `SharedAccountContext.updateNotificationTokensRegistration`, iOS's: every signed-in account registers the token
    with the other accounts' user ids; with notifications from all accounts off, the others register an empty token; a
    failed registration is tried again after the flood wait, at least 5 s, as Telegram X; the receiver ids are kept;
  - a push goes to the account of its receiver id, or to every account, then waits until TDLib has no pending
    notification; one TDLib can't show alone is fetched with a network request, as Telegram X's sync.
- **`core:resources`** (§9.8): a message's text, as iOS's `TelegramStringFormatting`: `Message.contentText`,
  `Message.serviceText` with `MessageTextContext` (and its `You`), `MessageDescription` (iOS's
  `descriptionStringsForMessage`; TDLib already has a `MessageText`), `NameList`, `DateArgument`, `User.fullName`,
  `StringResource.resolved`; `Localization.getString` resolves names and dates in arguments, with formatters of its own
  off composition's thread. The chat list takes them from there; its icons and thumbnails stay in `feature:chats`.
- **The shell:**
  - `NotificationContents` (common): Telegram for macOS's title (the chat, " 🔕" for a silent one, " → account" with
    several accounts), the sender as the subtitle in a group, the message's text, and the language pack's
    `Notification.LockedPreview` when TDLib hides the preview or the chat is secret; a spoiler's letters become "▒" (my
    choice: the references read don't show theirs);
  - `DesktopNotifications` (JVM): Nucleus's common DSL; a notification TDLib adds is shown, one it removes is taken off
    the screen, one the user dismisses goes to `removeNotification`, a click switches to its account; nothing for the
    account in view while the window is in front; macOS's permission is asked at start.
- **Not built:**
  - FCM, APNs, WNS, web push and drawing on Android and iOS;
  - a click opening the chat itself (no chat screen yet), replies and grouping by chat (the platform modules);
  - the push receiver ids survive no restart, which an FCM cold start will need;
  - an app can wait 10 s at most for its accounts before a push (my number).
- **Not checked:** a real notification. Nucleus shows them only from a packaged `.app` (`NotificationCenter`: "Requires
  a packaged .app bundle"), and one needs a signed-in account.

## 8. Open for the developer

1. **The stage's scope:** `core:telegram`'s side only (settings, the notification API, registering, push processing) with
   the platforms in the next stage; or Android's FCM and drawn notifications now too.
2. **Where notifications come from:** TDLib's notification API, as Telegram X and Unigram (TDLib applies mute, removes
   what was read, waits while another client is online, and is what `processPushNotification` produces); or iOS's own
   rule over new messages (`messagesForNotification`).
3. **Where FCM and drawing go:** the shell (`shared`), as stage 7's background tasks and transfer notification; a module of
   its own for FCM, so a build without Google services stays possible, as Telegram X's `google` flavour; or
   `core:telegram`'s Android source set.
4. **iOS:**
   - Apple gives push only to paid developer accounts (its supported capabilities table, as quoted on Apple's developer
     forums; the table itself not re-read), and Kotogram's profile is a free team's;
   - TDLib can't process APNs' payload [I], and the extension can't open the app's TDLib (§4);
   - so: no push on iOS for now, notifications while the app runs from TDLib's API; or APNs' plain alerts drawn by iOS
     from `loc-key` with Telegram's strings in the app [U].
   - macOS is the same, and its official client uses no APNs either (§1).
5. **The repositories:** one `NotificationSettingsRepository` in `peers` (iOS's notification files of
   `TelegramEngine.Peers` and its global settings), a `NotificationRepository` for the active notifications, and
   registering and push in `SharedAccountContext`; or another split. TDLib's request names as stages 5 and 8.
6. **Notifications from all accounts:** iOS's setting (on by default) and Desktop's, kept with the app's settings; or every
   account always.

## 9. The developer's answers (2026-12-06)

1. **The scope:** `core:telegram`'s side only: the notification settings, TDLib's notification API, registering every
   account's token and processing a push, in common code. FCM, drawing notifications and APNs come in a later stage.
2. **Where notifications come from:** TDLib's notification API. It is also what `processPushNotification` produces: with
   the API off, a push is processed and nothing is shown (`NotificationManager.cpp:880-885`).
3. **FCM and drawing:** in the shell (`shared`), as stage 7. The apps stay entry points that hand over to `shared`:
   Android's service merges in from `shared`'s manifest, iOS's Swift app delegate passes the token on, as Telegram for
   iOS keeps its `AppDelegate` in TelegramUI, not in the app's target.
4. **iOS:** no push for now; notifications while the app runs come from TDLib's API. macOS the same.
5. **The repositories:** iOS's three parts. `peers.NotificationSettingsRepository` holds TDLib's requests for a chat's,
   a topic's, a scope's and reactions' settings, the exceptions, the cloud sounds and the reset.
   `notifications.NotificationRepository` holds the account's active notification groups and their removal. Registering
   the token is an operation of `SharedAccountContext`, as iOS's `updateNotificationTokensRegistration`; the shell hands a
   push to a root `PushNotificationRepository`.
6. **Notifications from all accounts:** as iOS, on by default, kept in `app.preferences_pb` beside the proxies. Off, only
   the primary account shows notifications and registers its token.
7. **The desktop's drawing** (asked after "Nucleus's notifications now"): Nucleus's common DSL first, one system
   notification for each of TDLib's; grouping by chat, replies and the badge later through the platform modules.
8. **The text of a notification** (asked when the desktop's drawing needed it): the chat list's message text moves to
   `core:resources`, as iOS's `TelegramStringFormatting`, for the list and the notifications both.

## 10. What push still needs (written down on 2026-12-06)

`core:telegram` already registers every account's token and processes a push (§7). What is left, per platform; [U]
marks what wasn't checked.

**Android (FCM):**

1. Outside the code, the developer's:
   - a Firebase project with an Android app `com.xbot.kotogram` (the `applicationId`);
   - the FCM credentials of that project on my.telegram.org, in the app's settings (the form exists, per the developer;
     which credential it takes, the legacy server key or a service account of HTTP v1, wasn't checked [U]);
   - `google-services.json` kept out of git, as the API keys are, or Firebase initialised by hand from
     `local.properties` through BuildKonfig.
2. In the shell (`shared/androidMain`, §9.3):
   - `firebase-messaging` and Firebase's setup in `android-app`;
   - a `FirebaseMessagingService` whose service merges in from `shared`'s manifest: `onNewToken` feeds
     `ApplicationBindings.notificationToken` with `DeviceTokenFirebaseCloudMessaging(token, encrypt = true)`;
     `onMessageReceived` passes FCM's data plus `google.sent_time` and `google.notification.sound` as JSON to
     `PushNotificationRepository.processPushNotification`, as Telegram X's `DefaultFirebaseMessagingService`;
   - FCM gives the service only seconds: a push that runs long moves into a foreground service or WorkManager, as
     Telegram X after 7 s (`PushProcessor.java:171-293`);
   - drawing: `NotificationContents` into Android's notifications, with channels; a notification TDLib removes is
     cancelled, a dismissed one goes to `removeNotification`, a tap opens the app on its account;
   - asking for `POST_NOTIFICATIONS` (Android 13+), also wanted by stage 7's transfer notification.
3. In `core:telegram`: the receivers' ids kept across restarts (an FCM push can start the process cold), and
   `onDeletedMessages` waking every account, as Telegram X.

**iOS (APNs):**

1. Outside the code: the paid Apple Developer Program (a free team's profile can't have the Push Notifications
   capability); an APNs key or certificate on my.telegram.org (the iOS form); the capability and `aps-environment` in
   the Xcode project.
2. In the app: a Swift `@UIApplicationDelegateAdaptor` passing `didRegisterForRemoteNotificationsWithDeviceToken` to
   `shared/iosMain` as `DeviceTokenApplePush(token, isAppSandbox)`; the rest in `shared/iosMain`.
3. How the server's alert is drawn: iOS draws it from `loc-key` with Telegram's push strings in the app's bundle [U];
   TDLib can't process an APNs payload, and an extension can't open the app's TDLib (§4).
4. While the app runs: local notifications from TDLib's API through `UNUserNotificationCenter`, as on the desktop.

**macOS (APNs):** as iOS, plus the token through the app delegate Nucleus owns (FFM in `appkit` or Nucleus's support
[I]) and the entitlement in Nucleus's packaging [U]. The official macOS client doesn't use APNs (§1).

**Windows (WNS) [U]:** an MSIX package with identity, an app in Microsoft Partner Center whose package SID and secret go
on my.telegram.org, a channel from WinRT through FFM; what Telegram sends over WNS (a toast or raw data) unknown.

**Web push [U]:** `deviceTokenWebPush` from a service worker's subscription.

**The desktop's notifications, live:** package the app (`:jvm-app:packageDmg` on macOS; Nucleus shows notifications
only from a `.app`) and run it with a signed-in account.

