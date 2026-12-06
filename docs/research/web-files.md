# Files on the web

What happens to TDLib's files in the browser, and which layer owns each part: td-pack (TDLib built for the web),
tdlib-kmp's base module (`TdLib`, `WorkerTdLib` and the worker's protocol), its `client` module (`TdClient`), or
Kotogram. Raised on 2026-11-08 with the sign-up photo, which went through TDLib's file generation instead
(`GeneratedPhotos`). Researched on 2026-12-06; nothing is built.

## 1. The layers today

| Layer | What it is on the web | Files |
|---|---|---|
| **td-pack** (`scripts/pack/web.sh` at `v1.8.71`) | TDLib without threads as one Emscripten module, and `index.mjs` over its raw exports | Links Emscripten's old file system (`-lidbfs.js -lworkerfs.js`) and exports `FS`, `IDBFS` and `WORKERFS`. "The package has no Web Worker: the application writes its own." |
| **tdlib-kmp, base** (`WorkerTdLib`, alpha04) | `TdLib` over a worker: `create`, `send`, `receive`, `execute`, `setLogMessageHandler`, and `{ wake }` | None. Its KDoc says the worker "also owns storage: what is mounted where, and when it is written, is the application's". Its sample worker (`tdlib-web-worker-test/web-worker/worker.js`) mounts IDBFS at `/tdlib`. |
| **tdlib-kmp, client** (`TdClient`) | Typed requests and updates, the same on every platform | None: `readFilePart` and `writeGeneratedFilePart` are ordinary requests. |
| **Kotogram** | `core/telegram/impl/worker/worker.js` (the sample, unchanged), the `Worker` created in `PlatformAccount.web.kt`, the paths in `WorkerAccountDirectories` | Everything: the mounts, the sync, the paths, reading through `readFilePart`, uploading through file generation. |

The split copies Room's web support, which `WorkerTdLib`'s KDoc names as its model:

| Room on the web | TDLib on the web |
|---|---|
| SQLite's WASM build (sqlite.org), which brings its own OPFS storage | td-pack |
| `androidx.sqlite:sqlite-web`'s `WebWorkerSQLiteDriver`: a protocol and no storage | tdlib-kmp's `WorkerTdLib` |
| A sample worker in a test module (`sqlite-web-worker-test/web-worker/worker.js`), copied into the app as a local npm package. It keeps the database in OPFS (`sqlite3.oo1.OpfsDb`) | `tdlib-web-worker-test/web-worker/worker.js`, copied into Kotogram. It keeps everything in IDBFS |
| Room | `TdClient` |

Room 3.0's release notes say the driver "does not ship with a default worker", and "a future version of the Web
driver might contain a default worker published in NPM". tdweb, TDLib's own web wrapper, folds every layer into one
package.

## 2. What happens now

- **Storage.** The worker mounts Emscripten's IDBFS at `/tdlib`, and every account's database and files are under it
  (`/tdlib/accounts/account-N/{db,files}`). IDBFS is the in-memory MEMFS plus a copy in IndexedDB, kept by
  `FS.syncfs` (Emscripten 6.0.12, the package's `td_wasm.js`):
  - at start, `syncfs(true)` reads every entry back into memory before TDLib starts: every account's database and
    every file it ever downloaded;
  - every 5 s, and before `authorizationStateClosed` is reported, `syncfs(false)` walks the whole tree and puts every
    file whose mtime changed into IndexedDB whole (`getLocalSet`, `reconcile`, `loadLocalEntry`). That means
    `db.sqlite` and `td.binlog` after any change, and a file being downloaded on every tick until it is done;
  - everything stays in the worker's memory until the tab closes.

  For scale, the desktop's databases on the developer's Mac: 0.3 MB for the current account, 7.8 MB for an older one.
  Not measured in a browser.
- **Reading.** `FileRepository.readFilePart`, which Coil's `TdlibFileFetcher` uses on the web: the bytes come back as
  base64 inside TDLib's JSON and are parsed on the page. TDLib's docs say `readFilePart` "is intended to be used only
  if the application has no direct access to TDLib's file system, because it is usually slower than a direct read".
- **Uploading.** Only `GeneratedPhotos`: `InputFileGenerated`, then the whole JPEG in one `writeGeneratedFilePart`, as
  base64 in JSON. The generated file lands in the files directory, so in memory and in IndexedDB as well.
- **Playing.** Nothing plays video or audio yet. A browser player needs a URL.
- **Eviction.** Kotogram never asks for persistent storage (`navigator.storage.persist()`). The browser may clear
  best-effort storage under storage pressure (Storage Standard), and the TDLib databases with it. Not observed.

Today the web's screens download only small files: chat photos and emoji.

## 3. Other references

- **tdweb** (`example/web/tdweb`, TDLib at `fb93d53`):
  - the database on IDBFS (`/dbfs`, synced every 5 s), the files on plain MEMFS (`/inboundfs`), and
    `store_all_files_in_files_directory`, so that every file goes there;
  - a finished download is read once, put into IndexedDB as a Blob under the file's remote unique id and unlinked from
    memory. Every `file` the page gets carries `idb_key`, and the page reads the Blob itself;
  - uploads go through its own `inputFileBlob`. The worker mounts the Blob with WORKERFS, which reads the Blob only when
    TDLib reads the file, and sends TDLib `inputFileLocal` with that path;
  - the worker answers `readFilePart` itself, and the bytes are transferred to the page without a copy;
  - the cost: TDLib no longer has a moved file. Its next check drops the file's local location, and the Blobs are
    tdweb's own cache, which `getStorageStatistics`, `optimizeStorage` and `deleteFile` don't see.
- **Telegram Web A** (web.telegram.org/a; its own MTProto, not TDLib):
  - media are kept in Cache Storage per account (`util/cacheApi.ts`);
  - video and audio stream through its service worker (`serviceWorker/progressive.ts`). It answers the player's `Range`
    requests in parts of 0.5 MB, asks the page for each part, and caches only the first 2 MB of a file;
  - Web K has a service worker of the same kind (`lib/serviceWorker/stream.ts`, not read).
- **TDLib** treats a file gone from disk as not downloaded. `FileManager::check_local_location` drops its local
  location and its finished entry in the download manager, and the file downloads again when asked.

## 4. Who owns what

What falls out of Room's split: the engine's package provides kinds of storage, the driver carries messages and owns
no storage, the worker chooses the storage, and the application decides what to keep.

| Concern | Layer | Why |
|---|---|---|
| Storage that persists without a copy in memory (OPFS) | **td-pack** | It is a capability of the build: which file systems are linked. SQLite's WASM build ships its OPFS storage the same way. With the old file system, IDBFS is the only persistent one. |
| What is mounted where, and when it is written | **the worker, Kotogram's** | Both libraries say so, as Room does. |
| Handing TDLib a file the user picked, and reading a file's bytes on the page | **Kotogram** with OPFS; **tdlib-kmp, base** without it | With OPFS the page and TDLib share one storage, as an application and TDLib share a disk elsewhere, and these are plain paths. While TDLib's files live in the worker's memory, only the worker reaches them, so it needs commands in the protocol `WorkerTdLib` owns. tdweb has them in its wrapper (`inputFileBlob`, its own `readFilePart`). |
| Typed TDLib API | **tdlib-kmp, client** | Nothing changes: it doesn't know the platform. |
| What to keep across reloads, video streaming, `navigator.storage.persist()`, which file the user picks | **Kotogram** | Product decisions on top of TDLib's API (`downloadFile`, `readFilePart`, `optimizeStorage`). |

## 5. Findings for the libraries

- **td-pack: no OPFS.** Emscripten's WasmFS has an OPFS backend. Linked with `-sWASMFS -lopfs.js` and with `OPFS`
  exported, a worker mounts it with `FS.mount(OPFS, {}, '/tdlib')` (`libwasmfs.js`, `libopfs.js`). TDLib then reads and
  writes OPFS directly, its database included: nothing in memory, no copies every 5 s, partial downloads kept across
  reloads.
  - The backend suspends on OPFS calls unless the build has pthreads (`libwasmfs_opfs.js`). td-pack builds TDLib
    without threads, so JSPI (or Asyncify) fits. Under JSPI the calls of `index.mjs` become asynchronous, which the
    worker's protocol already is. JSPI ships in Chrome and Edge 137+, is announced for Firefox 153, and Safari's status
    is unclear. Asyncify works everywhere, at a cost in size and speed.
  - pthreads would need SharedArrayBuffer and so a cross-origin-isolated site (COOP/COEP). That blocks cross-origin
    iframes such as Mini Apps unless they send the same headers.
  - WasmFS has no WORKERFS (its backends: memory, OPFS, JS file, fetch, Node). A picked file is then copied into OPFS,
    a stream from disk to disk, instead of mounted.
  - Not tried.
- **With OPFS, tdlib-kmp's protocol stays as it is.** WasmFS mounts the OPFS root (`navigator.storage.getDirectory()`),
  so `/tdlib/…` in the worker are the files the page sees in OPFS:
  - the page writes a picked file there itself (`createWritable`, in every browser since 2025: Safari from 26) and
    sends `InputFileLocal` with its path;
  - it reads TDLib's files itself (`getFile()`: a file on disk, not a copy in memory);
  - WasmFS looks a child it hasn't cached up in OPFS (`Directory::Handle::getChild`, then the backend's `getChild`),
    so TDLib finds a file the page wrote. From the sources, not tried.
- **Without OPFS, the protocol has no file commands.** It has `create`, `send`, `receive`, `execute` and
  `setLogMessageHandler`. Through `WorkerTdLib` an application can't put a picked file into the worker's memory, or
  take bytes out without base64; it needs a channel of its own beside it. Commands such as `mount` (a picked file at a
  path through WORKERFS), `unmount` (after the upload) and `read` (bytes transferred) would fill the gap. Not worth it
  if td-pack moves to OPFS.
- **tdlib-kmp: the sample worker.** It keeps everything in IDBFS. Once td-pack has OPFS, it would mount OPFS, as Room's
  sample does. A worker published in npm, which Room plans, would also end Kotogram's rule that the worker's
  `package.json` must match the library's TDLib version.

## 6. Kotogram with the published libraries

Storage stays the worker's choice, Kotogram's copy:

| Option | Database | Files | TDLib is the source of truth | Kept across reloads | In memory |
|---|---|---|---|---|---|
| **A. As now** | IDBFS | IDBFS | yes | everything | everything |
| **B. Split by folder** (own) | IDBFS | IDBFS for small folders (`profile_photos`, `thumbnails`, `stickers`), MEMFS for the rest | yes | the database, small files | everything of this session |
| **C. tdweb over OPFS** | IDBFS | MEMFS; finished files moved to OPFS | no: a cache of ours | the database, files | files being written |
| **D. Own file system** (own) | IDBFS | in memory while written, then OPFS at the same path, read with `FileReaderSync` | yes | the database, files | files being written |

- B relies on TDLib's folder names (`get_files_dir`), which tdweb lists too. The worker mounts the folders when an
  account starts.
- D is a mount type of our own on Emscripten's internal FS API.
- None of them helps the database: only td-pack's OPFS does.

The rest:

- **Uploads:** WORKERFS in Kotogram's worker, as tdweb. Without file commands in `WorkerTdLib`, the page talks to the
  worker over a `MessagePort` of its own, sent once in a message without an `id` (`WorkerTdLib` ignores messages
  without `id`, `error`, `wake` or `level`). Kotogram keeps the `Worker` it creates and gives `core:telegram` a web way
  to turn a picked file into `InputFileLocal`. WasmFS has no WORKERFS, so once td-pack has OPFS this becomes the page
  writing the file into OPFS. Worth building only if the web must send files before then.
- **Reading:** `readFilePart` stays for images. Video needs a URL: a Blob from the worker, or Web A's service worker
  answering `Range` requests while TDLib downloads. That belongs to the chat screen.
- **Persistent storage:** `navigator.storage.persist()` once at start, in the web shell.

## 7. The developer's decision (2026-12-07)

As tdweb, within the published libraries; td-pack and tdlib-kmp stay as they are. Before it, the developer asked for
the cleanest solution, a file system TDLib uses as a disk (§5); it needs either patches of TDLib and WasmFS
(sockets, file times) or a file system of our own over OPFS.

Built:

- **The worker** keeps only `/tdlib`, the databases, in IndexedDB. `WorkerAccountDirectories` puts TDLib's files
  directory outside it, in memory (`/files/accounts/account-N`), as tdweb's `inboundfs`.
- **`WebFileRepository`** wraps the common `FileRepository` on the web. A finished download moves into OPFS
  (`WebFileCache`, a file under its remote unique id, named like the account's other web storage, so removing the
  account removes it) when it is first read, and TDLib deletes its copy (`deleteFile`). Later, `downloadFile`,
  `prefetchFile` and `readFilePart` answer from OPFS without TDLib. Reads of one file at a time share one move.
- **The cost, as in tdweb:** TDLib doesn't see the moved files. `getStorageStatistics` and `optimizeStorage` don't
  count them, and `file()` and `status()` show them as not downloaded.
- **Persistent storage:** the web shell asks for it once at start.
- **Not built:** uploads through WORKERFS (with the composer); video (with the chat screen).
- Not run in a browser.

## 8. Uploads (2026-12-07)

The developer's choice: a file the user picks reaches `core:telegram` as FileKit's `PlatformFile` (FileKit 0.17.1,
`filekit-core`), and `FileRepository.inputFile` turns it into TDLib's `InputFile`:

| Platform | `PlatformFile` holds | TDLib gets | After |
|---|---|---|---|
| Desktop | a `java.io.File` | `InputFileLocal` with its path | — |
| Android | a file, or a `content://` Uri TDLib can't open | the path, or `InputFileGenerated` copied from the Uri when TDLib asks | Telegram X's `TD.createInputFile` and `TdlibFileGenerationManager` |
| iOS | an `NSURL`, maybe security-scoped | `InputFileGenerated`, copied when TDLib asks | Telegram X's `TD.createDocumentFile` |
| Web | the browser's `File` | `InputFileLocal` with a path where the worker mounted it with WORKERFS | tdweb's `inputFileBlob` |

- `GeneratedFiles` (every platform, a `ManagedOperation`) answers TDLib's `updateFileGenerationStart` for its own
  conversions with FileKit's `copyTo` and `finishFileGeneration`, an error included.
- On the web the page reaches the worker over a `MessagePort` of its own (`WorkerFiles`), sent once in a message
  without an `id`, as `WorkerTdLib` owns the worker's messages. The worker (`files`) mounts each file under
  `/uploads/N` and keeps it for the worker's life, as tdweb does.

## 9. Streaming (2026-12-07)

The developer's choice: streaming now, before the player.

- **`FileRepository.downloadFilePart(file, offset, count, priority)`**, every platform, after TelegramCore's ranged
  `fetchedMediaResource`: TDLib's synchronous `downloadFile` with `offset` and `limit` until
  `getFileDownloadedPrefixSize` covers the part, then `readFilePart`. Another part's `downloadFile` ends a synchronous
  one early (TDLib's docs), so the parts of one file wait for each other and the downloaded prefix decides. A player's
  data source on Android or iOS can use it later.
- **`FileRepository.streamUrl(file, mimeType)`** gives a media element on the web a URL under Kotogram's service
  worker (`core/telegram/impl/stream-worker`, a local npm package as the TDLib worker is), after Web A's
  `progressive.ts`:
  - it answers the element's `Range` requests in parts of 512 KB, with Web A's security headers;
  - Safari's probe of the first two bytes is answered from the size in the URL;
  - for every other part it asks the page that runs TDLib over a `MessageChannel` (`FileStreams`), with a timeout of
    60 s, and the page answers with `downloadFilePart`.

  Off the web `streamUrl` is `Unavailable`: a player reads TDLib's files itself.
- **The limit:** TDLib's files on the web live in the worker's memory, and MEMFS keeps a file as one array, so a part
  far into a big video takes memory up to it. A streamed file stays in memory until the page reloads.
- webpack emits the service worker next to `index.html` (`node_modules_kotogram-stream-worker_sw_js.js`), so it
  controls the page. Not run in a browser.

