# Chat folders and unread badges: how Telegram's clients load them

Read from source on 2026-12-05, not watched in a running app:

- Telegram Desktop: `telegramdesktop/tdesktop` `df09f14`, 2026-12-05.
- Telegram for macOS: `TelegramMessenger/telegram-macos` `048f6f1`, 2026-12-05. This is the repository telegram.org/apps
  links to. It has been on GitHub since 2026-10-09; `overtake/TelegramSwift` is gone.
- Telegram X: `TGX-Android/Telegram-X` `e220807`, 2026-12-03.
- TelegramCore, shared by the iOS and macOS apps: `TelegramMessenger/Telegram-iOS` master. The macOS app pins
  `submodules/telegram-ios` `3f811f46` from a private mirror, so this is the public copy, not the pinned one.
- TDLib 1.8.68: `~/AndroidStudioProjects/td-pack/td` `c15d3f5a5`. Kotogram runs 1.8.69.

The proposal in §7 is my own design, built on these sources.

## 1. Kotogram now

1. **The first frame has no folders.**
   - `ChatsDestination.item()` collects a cold flow with `collectAsStateWithLifecycle(emptyList())`.
   - The suite first gets a stand-in "All chats" child and no badge; the folders come a frame later.
   - This happens again each time `item()` enters composition: a new suite type, an account switch.
   - On iOS every change rebuilds UIKit's tabs (`setTabs`).
   - The data is already in memory by then: TDLib sends `updateChatFolders` from its own database at start (§2).
2. **Folder badges come late or never.**
   - TDLib sends a folder's counts only once it knows the whole folder (§2).
   - Kotogram loads 30 chats when the list's end is reached, and one page of the archive.
   - So after a sign-in, a folder gets its badge only once someone has scrolled through every chat it could hold.
3. **Two subscribers, two mappings, and lossy ones.**
   - The suite's destination and `ChatListViewModel` each collect `folderTabs()`.
   - A folder's custom emoji degrade to their fallback characters: the label is `name.text.text`.
   - Every folder gets the same `Folder` icon, though TDLib sends `ChatFolderIcon.name`.
   - The badge is a string made with `toString()` in the feature. It has no platform formatting and no spoken label.
4. **A folder list where Telegram shows none.** With no folders, the suite still gets one "All chats" child
   (`ifEmpty { … }`).
5. **A deleted folder stays selected.** `ChatListRoute(ChatListFolder(id))` outlives the folder, and nothing falls back to
   All chats.
6. **The Chats tab's badge counts unread chats, muted ones included** (the main list's `UpdateUnreadChatCount.unreadCount`).
   `UpdateUnreadMessageCount` isn't reduced at all.

## 2. TDLib: when folders and counts arrive

- **Folders at start, from disk.** `MessagesManager::init` first calls `DialogFilterManager::init()` (`MessagesManager.cpp:10569`).
  That reads the folders from the binlog (`DialogFilterManager.cpp:651+`).
- **Counts at start, from disk.** `MessagesManager::init` then restores the stored counts of every chat list TDLib has
  counted before: main, archive and each folder (`:10680-10745`). It sends `updateUnreadMessageCount` and
  `updateUnreadChatCount` for each, before any network.
- **A list is counted for the first time once it is complete.**
  - When `list_last_dialog_date_` reaches `MAX_DIALOG_DATE`, `recalc_unread_count` runs (`:34263-34265`, `:9738-9752`).
    From then on the counts follow every change and are saved.
  - A folder is built over the main list and the archive. When either of those grows, every list is re-checked
    (`update_last_dialog_date`, `:34133-34145`).
  - So a folder completes once the chats it draws from are all known.
- **TDLib loads only one server page on its own.**
  - `preload_folder_dialog_list` walks TDLib's database to the end, then asks the server for one page (`:14326-14347`).
  - Further server pages load only for pending `loadChats` (`on_load_folder_dialog_list`, `:14195-14220`).
  - `loadChats` returns 404 once a list is complete, and TDLib chooses the page size (`td_api.tl`).

This holds for the main list too. After a sign-in TDLib sends no unread counts for any list until that list has been
loaded to the end: `send_update_unread_message_count` requires `is_message_unread_count_inited_` (`:27306`), and only
the recount and the restore from disk set it. So the client has to load a list to the end once. TDLib then keeps the
counts and restores them at every start.

## 3. Telegram Desktop

- **Folders are there before the window.**
  - Sign-in requests `messages.getDialogFilters` before it creates the session (`intro/intro_step.cpp:212-218`), and
    hands the result to `ChatFilters::setPreloaded` (`:249`). The first frame of the main window has them.
  - Later they reload into the same per-session `Data::ChatFilters`, which fires `changed()`.
- **One unread state per list.**
  - Every folder has its own `Dialogs::MainList`, with `unreadState()` and `unreadStateChanges()`.
  - `Data::UnreadStateValue(session, id)` gives the current value, then its changes (`data/data_unread_value.cpp:42`).
    For All chats it is the main list minus the archive.
  - The column (`window/window_filters_menu.cpp:625-645`) and the tabs (`ui/widgets/chat_filters_tabs_strip.cpp:238`) use
    the same stream.
- **Folder badge.**
  - Unread chats plus chats marked unread. Muted ones are subtracted only when `includeMutedCounterFolders` is off (it
    defaults to on).
  - Muted look when every unread chat is muted; "99+" above 999.
  - Spoken as "N unread chats".
- **Total badge.** Settings `countUnreadMessages` and `includeMutedCounter`, both on by default (`core/core_settings.h:1097-1099`).
- **Column or tabs.**
  - Without folders (`has()` means more than All chats), neither shows.
  - With folders, the column shows unless the `chatFiltersHorizontal` flag is on (off by default) or the window lacks the
    room (`window_session_controller.cpp:1850-1860`).
  - `ChatsFiltersTabsMode` picks text, icons or both.
- **Selection is per window** (`SessionController::_activeChatsFilter`). If a folder disappears, `checkOpenedFilter`
  returns to All chats (`:2231-2242`).
- **It loads every chat in the background.**
  - `ApiWrap::requestMoreDialogsIfNeeded` keeps requesting the main list after each page until it is complete
    (`apiwrap.cpp:1055`, `:1081-1098`).
  - It loads the archive while a folder needs it, and the folders' explicitly included chats (`ChatFilters::loadNextExceptions`,
    `data_chat_filters.cpp:942`).
  - That is what makes every folder's count right.

## 4. Telegram for macOS

- **The flag** is `ChatListFoldersSettings.sidebar`, a local setting.
  - Off (the default): tabs over the chat list. On: the folder column (`packages/InAppSettings/…/ChatListFilterPreferences.swift:44-60`).
  - `chatListFilterPreferences` combines it with the folders and the tag setting into `ChatListFolders(list, sidebar, showTags)`
    (`:115`).
- **One badge stream per account, shared.**
  - `chatListFilterItems` (`:153`) hands every subscriber the same per-account computation: `SharedChatListFilterItemsContext`,
    reference-counted, disposed with the last subscriber.
  - It yields `ChatListFilterBadges(total, filters: [filter, count, hasUnmutedUnread])`:
    - `count` is unread chats per folder (`ChatListFilterBadgeCounts.swift`). All chats gets none.
    - `total` is the app badge, `renderedTotalUnreadCount`, under the in-app settings.
  - The settings default to unread chats without the muted ones (`.filtered`, `.chats`, `InAppNotificationSettings.swift:110`).
  - Folders and counters live in Postbox on disk, so the first value is real data.
- **The chat list owns the folder state.**
  - `FilterData` holds the selected folder, the folders, the flag and the badges (`docs/STATE_MACHINES.md`, CHAT-M8).
  - The column gets that state mapped to `SidebarState(tabs, selectedFilterId)` with `distinctUntilChanged`, plus the same
    badge stream (`packages-integration/bridges/SidebarUIIntegration.swift:56`, `SidebarUI/…/LeftSidebarController.swift:276,322`).
  - Choosing a folder from anywhere calls `updateFilter { withUpdatedFilterId }` (`SidebarUIIntegration.swift:21`).
  - A folder that disappears sends the list back to All chats (`ChatListUI/…/ChatListController.swift:1463-1476`).
- **The global badge.** `GlobalBadgeNode` sums the other accounts for the Dock and the status bar icon.
- **It loads every chat in the background once there are folders.**
  - TelegramCore's `managedChatListHoles` normally fills only the holes the views show.
  - With at least one folder, it also queues the latest hole of the main list and of the archive
    (`TelegramCore/Sources/State/ManagedChatListHoles.swift:56-69`).
  - Scrolling still loads. Postbox collects the first hole in the window of every open chat list view
    (`Postbox/Sources/ViewTracker.swift:438-450`). That window grows as the list scrolls.
  - The folders' holes are appended after the visible ones. Only one request runs at a time (`currentHole`,
    `ManagedChatListHoles.swift:6-33`), and a running one isn't preempted.
  - Each filled page changes Postbox's views, and that picks the next hole. There is no timer and no loop: it stops
    when neither list has a hole left, and starts again when a new one appears.
  - Folders are filters the client applies; the server sends no folder counts. Desktop loads every chat for the same
    reason.

## 5. Telegram X (TDLib)

- **Folders and counters are held at the account.**
  - `Tdlib` keeps the folders, `mainChatListPosition` and `areTagsEnabled` from `updateChatFolders`
    (`Tdlib.java:8247-8266`).
  - It keeps a counter per chat list from both unread updates (`:9229-9240`). A list's counter is −1 until TDLib sends
    one (`:478-490`).
- **Tabs read them synchronously.** When built, the folder tabs read `tdlib.getCounter(list)` directly
  (`MainController.java:2994-3000`), then follow the listeners.
- **Two separate badge settings.** Folders count chats or messages by `getChatFolderBadgeFlags`, apart from the app
  badge's `getBadgeFlags` (`:3048-3066`).
- **Lists load only as the screen pages** (`TdlibChatList`), so folder counts depend on what TDLib has counted.

## 6. Side by side

| | Telegram Desktop | Telegram for macOS | Telegram X | Kotogram now |
|---|---|---|---|---|
| Folders in the first frame | preloaded at sign-in, then the session's store | Postbox | TDLib's update, held at the account | cold flow, empty first frame |
| Folder counts complete | loads every chat in the background, always | loads every chat in the background once there are folders | what TDLib sent | after scrolling to the end |
| Folder badge | chats + marked, muted included; muted look; 99+ | unread chats; All chats none | chats or messages, a setting | unread chats, muted included |
| Total badge | messages, muted included (settings) | chats, muted excluded (settings), every account | flags | main list's chats, muted included |
| One computation for all views | per-list stream | per-account shared context | account fields | two subscriptions |
| Column or tabs | `chatFiltersHorizontal`, else by room | `ChatListFoldersSettings.sidebar` | tabs | by the suite's type |
| Selected folder | per window | the chat list's `FilterData` | the pager | the chats tab's root key |
| Folder deleted | back to All chats | back to All chats | — | stays |

## 7. Proposal (own design)

The aims:

- folders and badges are in the first frame whenever TDLib has them;
- every folder is counted after a sign-in, without scrolling;
- every surface shows the same thing from one computation;
- the navigation shell holds none of it.

### 7.1 One hot folder state per account

- **What the store keeps.** `ChatStore` keeps reducing `updateChatFolders` and `updateUnreadChatCount`, and now
  `updateUnreadMessageCount` too.
- **What the repository exposes.** A repository in `feature:chats` exposes `folders: StateFlow<ChatFolders?>`.
  - It is built in the account's scope (`AccountContext.scope`) and wakes only for those three updates.
  - It is `null` until TDLib's first `updateChatFolders`, which comes from disk at start.
- **The model holds TDLib's own classes.**
  - `ChatFolders` is the ordered list: the main list at `mainChatListPosition`, plus `areTagsEnabled`.
  - Each `ChatFolder` holds:
    - the `ChatList`;
    - its `ChatFolderInfo` (none for the main list);
    - its latest `UpdateUnreadChatCount` and `UpdateUnreadMessageCount`, each `null` until TDLib has counted the list,
      as Telegram X's −1.
- **Why a `StateFlow`.** A `StateFlow` held by the account is what Telegram X's fields, Desktop's `ChatFilters` and macOS's
  shared context have in common.
  - `collectAsState()` starts from `.value`, so there is no empty frame.
  - The shell's item, the phone's folder strip and the chat rows' tags read the same instance.

### 7.2 TDLib counts every folder

- **A follower of the account loads the lists.** `ChatListLoader` (an `AccountUpdates` in `feature:chats:data`) waits for
  `authorizationStateReady`. Then it loads, one at a time, each list TDLib hasn't counted, with `LoadChats(list, 100)`
  until 404.
- **No flag of ours.** The need comes from TDLib's own state: a list in `ChatFolders` (or the archive) without an
  `UpdateUnreadChatCount`.
  - After the first complete load, TDLib restores every count from disk.
  - On later starts the loader finds nothing to do, unless a new folder arrives.
- **The shape** is the one `loadStories()` already has: `do { LoadChats } while (not 404)`.
  - Each call suspends until TDLib answers, so one page is in flight at a time.
  - The screen's own `loadMore` on scroll stays as it is.
  - Unverified: that TDLib's per-list queue (`load_list_queries_`) keeps the screen's request waiting no longer than the
    page in flight.
- **This is what Telegram's own clients do.**
  - Desktop does it always (`requestMoreDialogsIfNeeded`).
  - The Apple apps do it once there are folders (`managedChatListHoles`), one hole at a time.
  - The cost is one full pass over the chat list per account after a sign-in, with page sizes TDLib chooses. Later
    starts read the counts from disk.
- **One difference from the Apple apps.** Under TDLib, even the Chats tab's own count needs that pass, because TDLib
  sends no counts for a list it hasn't seen whole (§2). So the condition is "TDLib hasn't counted a list we badge", not
  "there are folders".
- **The alternative is Telegram X's:** load nothing, and show a badge only where TDLib has counted. After a sign-in that
  leaves every badge empty until the list has been scrolled to the end.
- **Unverified:** that TDLib merges this load with the screen's own `loadMore` of the same list. Its per-list load queue
  (`load_list_queries_`) suggests so, but I haven't confirmed it.

### 7.3 One mapping; the badge carries numbers

- **One memoising mapper** in `feature:chats:impl`, like the rows' mapper, turns `ChatFolders` into the suite's items:
  - the key `ChatListRoute(list)`;
  - the title with its custom emoji;
  - the icon from `ChatFolderIcon.name`, as Desktop's `LookupFilterIcon` and Telegram X's `TD.findFolderIcon` do;
  - the badge.
- **Both views use it.** The chats destination and the phone's folder strip read its output. The view model seeds the
  strip from `folders.value`.
- **The badge carries numbers.** `NavigationSuiteBadge` becomes `(count: Int, muted: Boolean)`.
  - The design system formats it per platform: UIKit's `badgeValue`, Material's `Badge`, the column's grey number.
  - It also gives the spoken label, Desktop's "N unread chats".

### 7.4 What the badges count

TDLib gives every number below; only the choice is open (§8).

- **Folder:** unread chats, muted included, with the muted look when none of them is unmuted:
  `UpdateUnreadChatCount.unreadCount` and `unreadUnmutedCount`. This is Desktop's default and what Kotogram shows now;
  macOS counts chats too.
- **All chats:** no badge, as on macOS, because the Chats tab carries the total.
- **The Chats tab (the account's total), one of:**
  - unread unmuted chats, macOS's default: `unreadUnmutedCount` of the main list. The unit is then chats everywhere.
  - unread unmuted messages: the main list's `UpdateUnreadMessageCount.unreadUnmutedCount`.
  - Desktop's messages with muted included.

### 7.5 Visibility and selection from TDLib

- **Visibility.** With no folders in TDLib's list, the Chats item has no children and the phone's strip doesn't show
  (Desktop's `has()`, macOS's `isEmpty`).
- **Selection.** The selected folder stays the chats tab's root key, as Desktop's per-window filter and macOS's
  `FilterData` do. When `updateChatFolders` drops it, the chat list's entry navigates to `ChatListRoute()` (Desktop's
  `checkOpenedFilter`, macOS's `shouldBack`).
- **Column or tabs.** The suite's type still decides between the column and the tabs, as Desktop does when the window
  lacks the room. A setting like `chatFiltersHorizontal` or `ChatListFoldersSettings.sidebar` would be Kotogram's own flag,
  so it is not proposed.

### 7.6 Later

The app's badge across accounts (Dock, launcher, the iOS icon, the window title) can sum the accounts' `folders` states,
as Desktop's `Core::App().unreadBadge()` and macOS's `GlobalBadgeNode` do.

### 7.7 Checks

- **Repository:** with a fake client, the first value carries folders sent before the subscription.
- **Loader:** it loads uncounted lists until 404 and leaves counted ones alone.
- **First frame:** a Compose test that the first frame of the Chats item has the folders.
- **Screenshots:** the column and the iPad's sidebar.
- **On a device, with the developer's consent:** after a fresh sign-in, every folder's badge appears without scrolling.

## 8. Open for the developer

1. **The Chats tab's number:** unread chats or unread messages; muted chats left out or included.
2. **All chats:** no badge, as on macOS, or Desktop's badge.
3. **The background pass:** loading the whole chat list once after a sign-in.
