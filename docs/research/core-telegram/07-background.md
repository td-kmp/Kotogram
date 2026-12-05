# Stage 7 of `core:telegram`: background work for sending and downloads

Read on 2026-12-06:

- Telegram for iOS `4334a02` (2026-11-30);
- Telegram X `e220807` (2026-12-03);
- Telegram for Android 13.4.4 `7606ec2` (2026-12-04), the official client, read on the developer's request;
- TDLib 1.8.71 `fb93d53`;
- Android's and Apple's documentation of that day (linked where used).

Line numbers are those commits'. What Android 16 did to Kotogram in the background was measured in
[online-status.md](../online-status.md).

## 1. Telegram for iOS

- **`SharedWakeupManager` (TelegramUI) gathers each account's tasks** as `AccountTasks` (`SharedWakeupManager.swift:13-50`):
  - state synchronisation after a push;
  - TelegramCore's important tasks, `AccountRunningImportantTasks` (`Account/Account.swift:1012`): the messages and
    stories being sent, and other flags;
  - live location, background audio, calls, the watch, and the account's UI in use.
  - Downloads have a field, but it is always false (`:274`).
- **In the background, any task holds a background task.**
  - `checkTasks` (`:999-1117`) begins `UIApplication.beginBackgroundTask("background-wakeup")` with a timer of
    `min(30 s, backgroundTimeRemaining − 5 s)`, and begins a new one when it fires, until no task is left
    (`:1047-1101`).
  - `AppDelegate` passes it the calls (`AppDelegate.swift:1300-1311`).
- **While a task runs, the account keeps its connection** (`shouldBeServiceTaskMaster = .always`), and its worker
  connections while messages or stories are sent. Presence stays `primary && inForeground` (`:1152-1170`).
- **Media being sent get a continued processing task** on iOS 26 (`:390-712`).
  - `PendingMessageManager.pendingMediaUploads` gives each message whose media waits for upload or is uploading, with
    its progress (`PendingMessageManager.swift:259, 414-432`).
  - 10 s after the app leaves the screen with such uploads (`backgroundTaskSubmissionDelay`, `:52`), it submits a
    `BGContinuedProcessingTaskRequest` with the strategy `.fail` (`:538-712`).
  - The system shows its title ("Uploading N media"), subtitle and progress in a Live Activity. The progress is the
    uploads' mean, updated every second.
  - It is cancelled when the app comes back or the uploads end.
  - If the system or the person stops it, the messages still uploading are deleted for this device
    (`cancelUploadingMessagesForCurrentTask`, `:472-501`).
  - Stories get one of their own (`:714-905`).
- **Downloads aren't kept in the background.**

## 2. Telegram X

- **Nothing keeps sending or downloads alive in the background.** The process lives as long as Android lets it, and
  TDLib sends and downloads meanwhile.
- **WorkManager runs only `SyncTask`**, a sync after a push (`sync/SyncTask.java`).
- **An instance is kept alive only for notifications**: pending ones or unprocessed pushes (`Tdlib.java:844-850`).
- **Its foreground services** are for pushes (`FetchNotificationService`, `specialUse`), contacts (`dataSync`), calls,
  audio and live location (`AndroidManifest.xml:168-337`).

## 3. Telegram for Android (the official client)

- **No WorkManager and no user-initiated jobs.** Its build has no `androidx.work`, and its manifest no
  `RUN_USER_INITIATED_JOBS` (`TMessagesProj/src/main/AndroidManifest.xml`).
- **A video being sent gets a foreground service**, `VideoEncodingService` (`dataSync`, `VideoEncodingService.java`).
  - Every video that needs converting is scheduled with it (`SendMessagesHelper.java:6680, 7004`;
    `MediaController.java:6670-6698`). So the service starts when the person sends, while they are in the app.
  - Its notification says "Converting video", "Sending video" or "Sending GIF" and shows the upload's progress. It moves
    on to the next video and stops after the last upload.
  - It stops when Android 15's `dataSync` limit of 6 hours a day runs out (`onTimeout`).
- **A story being sent gets its own**, `StoryUploadingService` (`dataSync`). So do a chat import (`ImportingService`)
  and the files' migration (`FilesMigrationService`).
- **Nothing else is held:** text, photos, files, downloads.
  - Its network core sleeps 10 s after the app leaves (`CONNECTION_BACKGROUND_KEEP_TIME`, `jni/tgnet/Defines.h:30`;
    `ConnectionsManager.java:800-835`).
  - It doesn't sleep while an upload or download request runs or waits (`jni/tgnet/ConnectionsManager.cpp:249-296`).
  - Those go on as long as Android keeps the process and its network.
  - [U] Under the network cut measured for Kotogram (§6), its photos, files and downloads would wait too. Only video
    and stories would go on, under their foreground services.
- **`KeepAliveJob`** (`KeepAliveJob.java`) is a `JobIntentService` job of at most 60 s. A push over its own background
  connection starts it, and the updates that follow end it (`tgnet/ConnectionsManager.java:494, 851, 991`).
- **`NotificationsService`** is an optional sticky service for that background connection, kept while the
  "pushService" setting is on (`ApplicationLoader.java:381-398`).

## 4. Telegram for macOS and Desktop

- A desktop app isn't stopped in the background, so there is nothing to keep alive.
- Telegram for macOS keeps every account's connection always ([02-connection.md](02-connection.md) §2).

## 5. TDLib 1.8.71

- **Sending survives a restart.** A message being sent stays in TDLib's binlog. After a restart, TDLib sends it again
  and announces it with `updateNewMessage` ([05-messages.md](05-messages.md) §5).
- **So do user downloads.** The download manager reads its list after the first `getDifference` and starts every
  unfinished download that isn't paused (`DownloadManager.cpp:82, 469-499, 555-570`).
- **Upload progress** is in `updateFile`: `remote.uploaded_size` while `remote.is_uploading_active`
  ([06-files.md](06-files.md)).
- **After the network comes back, TDLib may wait.** While `online` is false, a failed connection waits out a backoff of
  up to 300 s on Android and iOS. `setNetworkType` clears it ([online-status.md](../online-status.md) §2).

## 6. The platforms

### Android

- **Background network, measured on Android 16 (Samsung).** Five seconds after leaving the screen, the app is kept
  off the network (`blocked=APP_BACKGROUND`). Nothing arrives without a push or a foreground service
  ([online-status.md](../online-status.md) §1).
  - [U] That a running job's network lifts it on that device. Google documents a job's network constraint; WorkManager
    2.11.1 and 2.11.2 fixed constraints that passed while Android 15+ blocked the app's connectivity.
- **Google's choice of tool** ([data transfer options](https://developer.android.com/develop/background-work/background-tasks/data-transfer-options)):
  - a transfer the user started and should see the progress of: a user-initiated data transfer (UIDT) job;
  - a short task that should finish after the user leaves: a `shortService` foreground service (about 3 minutes), or
    WorkManager's expedited work;
  - anything else under 10 minutes: WorkManager.
- **UIDT jobs** ([UIDT](https://developer.android.com/develop/background-work/background-tasks/uidt)):
  - Android 14 and later, JobScheduler only: "There is currently no Jetpack library that supports UIDT jobs". Below
    14, WorkManager's foreground worker is the documented fallback.
  - The app can schedule one only while it is visible, or while it may start activities from the background.
  - It starts at once and needs a notification (`setNotification`). It may run long and is exempt from App Standby
    quotas.
  - The person can stop it from the Task Manager. That kills the process without `onStopJob`.
  - Needs the `RUN_USER_INITIATED_JOBS` permission.
- **Quotas:**
  - Expedited jobs get 30 minutes a day in the active bucket and down to 5 minutes in the restricted one
    ([power limits](https://developer.android.com/topic/performance/power/power-details)).
  - Since Android 16, regular and expedited jobs follow their quota even when started on screen or under a foreground
    service ([Android 16 changes](https://developer.android.com/about/versions/16/behavior-changes-all)).
  - WorkManager's long-running workers can use it up
    ([long-running workers](https://developer.android.com/develop/background-work/background-tasks/persistent/how-to/long-running)).
- **WorkManager 2.12.0** is the newest on Google's Maven.
- **Kotogram's SDK levels:** `minSdk` 29, `targetSdk` 37.

### iOS

- **Kotogram's minimum is iOS 18** (`IPHONEOS_DEPLOYMENT_TARGET`). Continued processing tasks exist only from iOS 26.
- **`UIApplication.beginBackgroundTask`** gives about 30 seconds after the app leaves. Telegram begins a new one while
  time remains.
  - Before iOS 26 it is Telegram's only tool, for media being sent too: `checkTasks` holds it for every task, and the
    continued task is skipped (`guard #available(iOS 26.0, *)`, `SharedWakeupManager.swift:539`).
  - `BGProcessingTask` runs when the system chooses (often charging and idle), and a background `URLSession` moves only
    its own transfers. Neither fits TDLib's uploads and downloads.
- **`BGContinuedProcessingTask`** (iOS 26,
  [Apple](https://developer.apple.com/documentation/backgroundtasks/performing-long-running-tasks-on-ios-and-ipados)):
  - Apple's guide says it "starts in the foreground", "in response to someone's action, such as tapping a button".
  - The system shows its progress in a Live Activity, where the person can cancel it.
  - Telegram for iOS submits its own 10 s after the app has left the screen, under its background task. [U] whether
    Apple accepts that on every iOS version.
  - [U] The identifiers: Apple asks for the bundle id as their prefix. Telegram's public `Info.plist` lists only
    `….refresh` in `BGTaskSchedulerPermittedIdentifiers`.

## 7. Kotogram now

- `SharedWakeupManager` (stage 2) decides each instance's `online` from the foreground and the primary account. It
  knows no tasks.
- `MessagesRepository.pendingMessageCount` (stage 5) counts the messages being sent per chat.
- `FileRepository.status` (stage 6) has an upload's progress. `DownloadsRepository` has TDLib's download counts and
  totals.
- `ManagedNetworkType` sends the network type again when the app comes to the front and an instance isn't ready.
- No job, service, notification or background task on any platform. On Android 16, a message sent just before leaving
  the app waits until the app comes back.

## 8. What maps to what

| iOS | Telegram for Android | Google's guidance | Kotogram now |
|---|---|---|---|
| `AccountTasks`, `checkTasks` | — | — | `SharedWakeupManager` without tasks |
| messages being sent: `beginBackgroundTask` | nothing; the network sleeps after 10 s | expedited work or `shortService` | `pendingMessageCount`; nothing holds the app |
| media being sent: `BGContinuedProcessingTask` | video and stories: a `dataSync` foreground service from the send on; photos and files: nothing | UIDT job (14+); WorkManager's foreground worker (10–13) | file status; nothing holds the app |
| downloads: not kept | nothing; the network stays awake while they run | UIDT job | `DownloadsRepository`; nothing holds the app |
| the connection kept while a task runs | the service's network | the job's network | `ManagedNetworkType`, only at the front |

## 9. What the stage builds (built on 2026-12-06 with the answers of §11)

- **`core:telegram:api`:**
  - `network.SharedWakeupManager`: `backgroundWork`, `backgroundTimeBegan()` and `cancelTransfers()`;
  - `BackgroundWork`: `None`, `Messages(count)` or `Transfers(uploadCount, downloadCount, progress)`.
- **`core:telegram:impl`, after iOS:**
  - **`AccountTasks`** per account: messages being sent, media being sent with their progress, active downloads and
    their bytes. `ManagedAccountTasks` reports them to the wakeup manager.
  - **`PendingMessages.pendingMediaUploads`**, iOS's: a pending message's main file and its upload progress, from
    `updateFile`.
  - **`DefaultSharedWakeupManager.backgroundWork`** is one of three:
    - `Transfers` while media are being sent or downloads run, from the moment the person starts them;
    - `Messages` once the app has left with messages being sent;
    - `None` otherwise.
  - **`cancelTransfers`** deletes the messages still uploading (`revoke` false) and pauses the downloads.
  - **`backgroundTimeBegan`:** `ManagedNetworkType` sends the network type again to an instance that isn't ready, so
    TDLib doesn't wait out its backoff.
- **The shell, `shared`:**
  - **Android** (`background`):
    - `AndroidBackgroundTasks` gives `Transfers` a UIDT job (`TransferJobService`, Android 14+) or WorkManager's
      foreground worker (`TransferWorker`, `dataSync`, Android 10–13), and gives `Messages` expedited work
      (`MessagesWorker`).
    - `BackgroundNotifications` shows the progress notification. Its Cancel goes to `TransferCancelReceiver`.
    - The manifest adds `RUN_USER_INITIATED_JOBS`, `FOREGROUND_SERVICE_DATA_SYNC`, the job service, the receiver, and
      WorkManager's foreground service with the `dataSync` type.
  - **iOS** (`IosBackgroundTasks`):
    - `beginBackgroundTask` for `Messages`.
    - `beginBackgroundTask` for `Transfers` wherever no continued task runs: on iOS 18, and when iOS 26 refuses
      one (the strategy is `.fail`). As Telegram, this gives about 30 s after the app leaves; TDLib goes on when it
      comes back.
    - On iOS 26, a `BGContinuedProcessingTask` for `Transfers`, with the strategy `.fail`. It shows the title, the
      percent and the progress. Its expiration cancels the transfers.
    - `Info.plist` permits `….transfers.*`.
  - **Desktop and web:** nothing.
- **Strings** (Kotogram's own, in `core:resources`): "Sending %d media", "Downloading %d files", "Sending messages…"
  and the channel's name. Cancel is the language pack's `Modal.Cancel`.
- **Not built:**
  - deleting the uploads after a stop from Android's Task Manager, at the next start;
  - asking for `POST_NOTIFICATIONS` (§11.6).
- **Not checked on a device:**
  - the UIDT job, its notification and the network under it on Android 16;
  - the continued task on iOS 26, including the wildcard identifier [U].

## 10. Open for the developer

1. **Android's tool.** Telegram X keeps nothing. The official client keeps only video and stories being sent, with a
   `dataSync` foreground service (§3).
   - As the official client: a `dataSync` foreground service with a progress notification while media are being sent,
     started when they are sent; nothing for text and downloads.
   - Google's guidance:
     - messages being sent: expedited WorkManager work, as iOS's 30 s background task;
     - media being sent, and downloads: UIDT jobs with a progress notification, as iOS's continued task;
     - Android 10–13: WorkManager's foreground worker.

     A UIDT job can be scheduled only while the app is visible, so it starts when the person sends or downloads.
   - One WorkManager foreground worker, with a notification, for all of it.
   - Nothing on Android: TDLib finishes after the next start.
2. **Downloads in the background.** iOS doesn't keep them alive; the developer's list asks for them. The options: both
   platforms, Android only, or neither, as iOS.
3. **When iOS's continued task starts.** Either as Telegram, 10 s after the app leaves the screen, or as Apple's guide,
   when the person sends the media.
4. **A task stopped by the system or the person.** Either delete the messages whose media were still uploading, as
   Telegram for iOS does, or leave them to TDLib, which goes on after the next start.

## 11. The developer's answers (2026-12-06)

The first answers came before §3 was read. After reading it, the developer asked for parity between the platforms.

1. **The scheme: Apple's and Google's rules, the same on both platforms.** Work the person starts gets a system task at
   the moment they start it.
   - Media being sent and downloads:
     - iOS 26: a continued processing task with its Live Activity;
     - Android 14+: a UIDT job with its notification;
     - Android 10–13: WorkManager's foreground worker.
   - The progress and a way to cancel are visible from the first second, on both platforms.
   - This replaces the first answer to 3 (as Telegram, 10 s after the app leaves).
2. **Downloads in the background: on both platforms**, through the same tasks.
3. **Messages without media:**
   - Android: expedited WorkManager work, with no notification on Android 12+;
   - iOS: `beginBackgroundTask`, as Telegram.
4. **A task the person cancels:** as Telegram for iOS, the messages whose media were still uploading are deleted for
   this device.
   - A stop by the system isn't a cancel on Android: Android retries the job (§6).
   - A stop from Android's Task Manager kills the process without a callback, so it can be handled only at the next
     start.
5. **Downloads when the person cancels:** paused (`toggleAllDownloadsArePaused`). They stay in TDLib's list and can go
   on.
6. **Android's notification permission:** not asked for now. Until the notifications' stage asks for
   `POST_NOTIFICATIONS`, Android 13+ shows the task only in its Task Manager.
