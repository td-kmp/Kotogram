# Stage 6 of `core:telegram`: files, progress, the image loader

Read on 2026-12-06:

- Telegram for iOS `4334a02` (2026-11-30);
- Telegram X `e220807` (2026-12-03);
- TDLib 1.8.71 `fb93d53`.

Line numbers are those commits'. Kotogram's `feature:media` was looked at only to compare.

## 1. Telegram for iOS

- **Files live in Postbox's `MediaBox`.**
  - Its status of a resource is `MediaResourceStatus` (`MediaResourceStatus.swift`): `Remote(progress)`, `Local`,
    `Fetching(isActive, progress)` and `Paused(progress)`.
  - `resourceStatus`, `resourceData`, `fetchedResource`, `cancelInteractiveResourceFetch` (`MediaBox.swift:774-1468`).
- **`TelegramEngine.Resources`** (`TelegramEngineResources.swift:278-558`):
  - `fetch`, `status`, `data`, `cancelAllFetches`, `pushPriorityDownload`;
  - storage: `collectStorageUsageStats`, `clearStorage`, `clearCachedMediaResources`;
  - `preUpload`.
- **`FetchManager`**, in TelegramUI, not TelegramCore (`FetchManager.swift:1-147`):
  - categories `image`, `file`, `voice`, `animation`;
  - priorities `userInitiated`, then `foregroundPrefetch`, then `backgroundPrefetch`;
  - user-initiated downloads per message (`interactivelyFetched`), cancel, pause and resume, raising the priority,
    and `fetchStatus`.
  - The downloads list is `RecentDownloadItem`.
- **Photos are progressive** (`PhotoResources.swift:59-268`): the message's own blurred mini thumbnail
  (`immediateThumbnailData`), then the smallest size, then the largest. Decoding and drawing live in the
  `PhotoResources` module, outside TelegramCore.
- **Status with progress** for a message's file is `messageFileMediaResourceStatus` (`FileMediaResourceStatus.swift:47`).
  It joins the download status and, while the message is being sent, its upload (`PendingMessageManager`'s
  `pendingMediaUploads`).

## 2. Telegram X

- `TdlibFilesManager` (`TdlibFilesManager.java`) keeps listeners per file: `onFileLoadProgress` and
  `onFileLoadStateChanged` (`:102-104`).
- Priorities by purpose, 1 to 32 (`:77-100`):
  - images 15;
  - a user's download 16, sharing 17;
  - streaming 20 to 25;
  - wallpapers 29, service files 30;
  - notifications 31 and 32.
- A download starts with `DownloadFile` and is cancelled with `CancelDownloadFile` once nobody waits (`:580-672`).

## 3. TDLib 1.8.71

- **Every file is a `file`** with `local` (`is_downloading_active`, `is_downloading_completed`, `downloaded_size`,
  `downloaded_prefix_size`) and `remote` (`is_uploading_active`, `uploaded_size`), and `expected_size`.
- **`downloadFile(file_id, priority, offset, limit, synchronous)`**: priority 1 to 32, higher first; the last asked
  wins a tie. Progress and the end come as `updateFile`. `cancelDownloadFile`.
- **A download manager** of its own, kept across restarts:
  - `addFileToDownloads(file_id, chat_id, message_id, priority)`;
  - `toggleDownloadIsPaused`, `toggleAllDownloadsArePaused`;
  - `removeFileFromDownloads`, `searchFileDownloads`;
  - `updateFileDownloads` (total size and count), `updateFileAddedToDownloads`, `updateFileDownload`,
    `updateFileRemovedFromDownloads`.
- **Photos** carry a `minithumbnail` (tiny JPEG bytes) and sizes.
- **Uploads:** `sendMessage` uploads the content's files itself, with progress in `updateFile` (`remote.uploaded_size`);
  `preliminaryUploadFile` starts one before sending.
- **Storage:** `getStorageStatistics`, `optimizeStorage`, `deleteFile`.
- **The web:** the worker owns the files; `readFilePart` gives their bytes.

## 4. Kotogram now, for comparison

- **`feature:media:{domain,data}`:**
  - `FileRepository`: `download(file)` waits for `updateFile` and cancels the download when the last waiter leaves;
    `readBytes(file)` for the web.
  - `CustomEmojiRepository`: custom emoji stickers by id, cached.
  - Coil: an `ImageLoader` per account (`AccountImageLoader`, bound in `AccountScope`) with `TdlibFileFetcher`, keyed
    by the file's remote unique id, over one memory cache for every account.
- **`core:designsystem`'s `NetworkImage`** shows a blurred thumbnail (the mini thumbnail's bytes) while the file
  loads. `RootNavigation` provides the account's loader through `koinInject<ImageLoader>()`.
- **No progress** anywhere, no user downloads, no uploads.

## 5. What maps to what

| iOS | TDLib | Kotogram now |
|---|---|---|
| `MediaBox`, `MediaResourceStatus` | `file`, `updateFile` | `FileRepository.download` |
| `FetchManager`, user downloads | `addFileToDownloads` and its updates | — |
| `pendingMediaUploads` | `updateFile` of a message being sent | — |
| `PhotoResources` (outside TelegramCore) | `minithumbnail`, `photo.sizes` | Coil in `feature:media:data`, `NetworkImage` |
| `TelegramEngine.Resources` storage | `getStorageStatistics`, `optimizeStorage` | — |

## 6. What the stage builds (built on 2026-12-06 with the answers of §8)

- **`resources.FileRepository`** in `core:telegram:api`, `TelegramEngine.Resources`' half:
  - `status(file)`: iOS's `MediaResourceStatus` (§8.2) from TDLib's file. An upload in progress shows as fetching with
    its progress, a download paused in TDLib's manager as paused;
  - `file(file)`: the file as TDLib has it when asked (`getFile`), then its `updateFile`s, as iOS's
    `MediaBox.resourceStatus` reads the file on disk and follows it, and Telegram X's `syncFile` asks `GetFile` (§8.5).
    A file inside another object (a chat's photo) is never updated by TDLib, so asking is what brings it up to date.
    Nothing is kept once nobody follows it;
  - `downloadFile(file, priority)` is TDLib's synchronous `downloadFile`: TDLib answers once the file is downloaded,
    has failed or was cancelled (`FileManager::download_file`, `on_user_file_download_finished`). The download is
    cancelled when the last one waiting leaves, as Telegram X does. `prefetchFile` starts one without waiting;
    `cancelDownloadFile`; `readFilePart` for the web;
  - `preliminaryUploadFile`, `cancelPreliminaryUploadFile` (iOS's `preUpload`);
  - `getStorageStatistics` and `optimizeStorage` (§8.3).
- **`FilePriority`**, Telegram X's table by purpose (§8.4).
- **`FileDownloads`**, what TDLib's download manager says: the paused files, its counts and totals. Paused downloads
  are read back with `searchFileDownloads` after a restart.
- **`resources.DownloadsRepository`**, TDLib's download manager (§8.3): adding a message's file, pausing one or all,
  removing, searching, and its counts and totals.
- **`stickers.CustomEmojiRepository`**, moved as it was.
- **`MessagesRepository.sendMessageAlbum`**; media goes through `sendMessage` with TDLib's input content, and its upload
  progress is the file's status (§8.3).
- **`core:media`** (§8.1), the image pipeline after iOS's `PhotoResources`, over `core:telegram:api` only:
  - Coil's fetcher of TDLib's files, its keyer and the account's `ImageLoader`, bound in `AccountScope` and keyed
    by the Koin scope's id;
  - `PhotoSizeMapper`: a `Photo` loads the smallest size that covers the view, or the largest;
  - `Photo.thumbnail()`: the blurred mini thumbnail, else the smallest size, for `NetworkImage`'s placeholder.
  - Partly built: iOS shows the mini thumbnail, then the smallest size, then the largest. `NetworkImage` has one
    placeholder, so the step through the smallest size comes with the message bubble.
- **Removed:** `feature:media:*`.

## 7. Open for the developer (answered in §8)

1. **Where the image pipeline lives:** Coil (the fetcher, the keyer, the account's loader) inside `core:telegram`, or a
   module of its own reading through `core:telegram:api`, as iOS keeps `PhotoResources` outside TelegramCore.
2. **A file's status:** iOS's `MediaResourceStatus` (remote, local, fetching, paused, with progress) built in
   `core:telegram`, or TDLib's live `file` for the screens to read.
3. **What else the stage takes:** media sending with upload progress (put off in stage 5); TDLib's download manager for
   user downloads; storage statistics and cleanup; iOS's progressive photos (the size by the view's size).

## 8. The developer's answers (2026-12-06)

1. **The image pipeline:** a module of its own, as iOS's `PhotoResources`. Files stay in `core:telegram`, which doesn't
   depend on Coil.
2. **A file's status:** iOS's `MediaResourceStatus`.
3. **What else:** all of it. Media sending with upload progress, TDLib's download manager, storage statistics and
   cleanup, and iOS's progressive photos.
4. **Priorities:** Telegram X's table by purpose.
5. **A file's current state** (asked after the first build, which kept every file's state of the session in a store of
   its own): as iOS. `getFile` when a status is followed, then `updateFile`; nothing is kept.
