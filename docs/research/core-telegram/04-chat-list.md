# Stage 4 of `core:telegram`: the account's store, the chat list, folders, forums and topics

Read on 2026-12-05:

- Telegram for iOS `4334a02` (2026-11-30);
- Telegram Desktop `df09f14` (2026-12-05);
- Telegram X `e220807` (2026-12-03);
- TDLib 1.8.71 `fb93d53`.

Line numbers are those commits'. How folders and their badges load is in
[folders-and-badges.md](../folders-and-badges.md) (Desktop, macOS, Telegram X, TDLib). Kotogram's `feature:chats` was
looked at only to compare.

This is the first of the developer's list of 2026-12-05. Messages, files, the image loader and background work are the
stages after it.

## 1. Telegram for iOS (TelegramCore, ChatListUI)

- **The list is one engine call.** `TelegramEngine.Messages.chatList(group:count:)` gives an `EngineChatList`
  (`TelegramEngineMessages.swift:702`, `ChatList.swift:3`). It has:
  - `items`, each an `EngineChatList.Item` (`ChatList.swift:144-166`): the rendered peer, the last messages, read
    counters, muted, the draft, presence, unseen mentions and reactions, `forumTopicData` and `topForumTopicItems`, story
    stats and more;
  - `groupItems`: the archive's row;
  - `additionalItems`: a promoted proxy or PSA chat;
  - `hasEarlier`, `hasLater` and `isLoading` (`:395-411`).
- **The screen asks by location.** ChatListUI's `chatListViewForLocation` (`ChatListNodeLocation.swift:225`) takes:
  - `.chatList(groupId)`, the main list or the archive, with a folder's predicate. It is the tail of the list with a
    `count` that grows as the screen scrolls, or the part around an index (`:229-291`).
  - `.forum(peerId)`, a forum's topics. They come out as the same `EngineChatList.Item`, with an `Id` of `.forum(threadId)`
    (`ChatList.swift:81-84`, `ChatListNodeLocation.swift:294-405`). One row type shows chats and topics.
- **What is missing is filled in the background.**
  - `managedChatListHoles` loads the main list and the archive one hole at a time, once there are folders
    (`ManagedChatListHoles.swift:41-90`).
  - `managedForumTopicListHoles` fills a forum's topic list a page at a time (`:147-215`). The pages are
    `channels.getForumTopics` (`ForumTopicsPage.swift:49-107`).
  - `ForumChannelTopics` is TelegramCore's live list of one forum's topics (`ForumChannels.swift:1585`).
- **Where the rest lives.**
  - `TelegramEngine.Messages`: `markAllChatsAsReadInteractively`, `togglePeersUnreadMarkInteractively`,
    `markForumThreadAsRead`, `searchForumTopics`, `peerThreads` (`TelegramEngineMessages.swift:449-1322`).
  - `TelegramEngine.Peers`:
    - folders: `updatedChatListFilters`, `updateChatListFiltersInteractively`, `requestUpdateChatListFilter` and its
      order (`TelegramEnginePeers.swift:794-826`, `ChatListFiltering.swift:585-1627`);
    - topics: `createForumChannelTopic`, `editForumChannelTopic`, `setForumChannelTopicClosed`,
      `setForumChannelTopicHidden`, `toggleForumChannelTopicPinned`, `setForumChannelPinnedTopics` and their
      notification exceptions (`:1403-1497`).
  - `engine.data`: one peer or user by id.
- **The tab's badge** counts unread messages and leaves muted chats out by default
  (`InAppNotificationSettings.swift:41-42`: `.messages`, `.filtered`).

## 2. Telegram Desktop

- **One `Dialogs::MainList` per list.** It loads every list in the background (`requestMoreDialogsIfNeeded`,
  [folders-and-badges.md](../folders-and-badges.md) §3).
- **A forum is a `Data::Forum`** with its own topic list (`data_forum.cpp`).
  - `requestTopics` asks 20 topics first, then 500 a page (`:41-43, 228-272`).
  - Updates reorder it (`reorderLastTopics`, `:323`).
  - A chat's row shows up to 8 topic names (`kShowTopicNamesCount`, `:45`).

## 3. Telegram X

- `Tdlib.java:1871` loads a list with `LoadChats`. `TdlibChatList` keeps the order from `updateChatPosition`.
- It follows forum updates (`TdlibListeners`), but never calls `GetForumTopics`: it has no topic list.

## 4. TDLib 1.8.71

- **Chat lists are TDLib's.** `loadChats(list, limit)` (`td_api.tl:13038`) loads more; the order comes in
  `updateChatPosition` and `updateChatLastMessage` (`:11787, 11792`).
- **A forum's topic list is not.**
  - `getForumTopics` is "a temporary method for getting information about the topic list from the server"
    (`:14330-14342`). It returns pages of `forumTopic`s with the next offsets (`:4774`).
  - Each `forumTopic` (`:4766`) carries everything a row needs: `last_message`, `order` (topics sort by it, descending),
    `is_pinned`, the unread counts, the read ids, the notification settings and the draft.
  - Changes come as `updateForumTopicInfo` (name, icon, closed, hidden: `:11951`) and `updateForumTopic` (pinned, read
    ids, counts, settings, draft: `:11964`).
  - There is no update for a topic's place in the list. The app keeps the list, as iOS and Desktop do.
- **Saved Messages' topics and a channel's direct messages topics are TDLib's**, as chat lists are:
  `loadSavedMessagesTopics` with `updateSavedMessagesTopic`, and `loadDirectMessagesChatTopics` with
  `updateDirectMessagesChatTopic` (`:13159, 13228, 11914, 11922`).
- **Counts.** `updateUnreadChatCount` and `updateUnreadMessageCount` give chats and messages, muted included or not,
  for a list TDLib has seen whole ([folders-and-badges.md](../folders-and-badges.md) §2).

## 5. Kotogram now, for comparison

- **`feature:chats:data`:**
  - `ChatStore` is already one store per account. It is a `ManagedOperation` with `state: StateFlow<ChatsState>`,
    reduced from every update by `ChatsReducer`.
    - The reducers are per area: users, peers, folders, chat lists, chats, chat actions, forums.
    - `ReduceTest` and `UpdateCoverageTest` pin them.
  - `ChatsState` holds chats, users, the lists' order, folders and their counts, supergroups, secret chats, typing,
    active stories, scope settings, forum topics and a few options.
  - `DefaultChatRepository` and `DefaultChatSearchRepository`.
- **`feature:chats:domain`:**
  - `ChatRepository`: `chatList(list)`, `loadMore(list)`, `folderTabs()`, `archive()`, `loadStories()`,
    `loadForumTopics(chatId)`, `chat(id)`, `chats(ids)`;
  - `ChatSearchRepository`;
  - `ChatListEntry`, which is close to iOS's `EngineChatList.Item`;
  - `ArchiveSummary`, iOS's archive `GroupItem`;
  - `ChatFolderTab`.
- **Forums now:** only the first 10 topics of a forum, for the names in its row. There is no topic list screen.

## 6. What maps to what

| iOS | TDLib | Kotogram now |
|---|---|---|
| Postbox, `AccountStateManager` | the database, updates | `ChatStore` (approved name: `AccountStore`) |
| `engine.messages.chatList`, `EngineChatList.Item` | `loadChats`, `updateChatPosition` | `ChatRepository.chatList`, `ChatListEntry` |
| archive `GroupItem` | `chatListArchive` | `ArchiveSummary` |
| `managedChatListHoles` | `loadChats` until 404 | the screen's `loadMore` only |
| `.forum(peerId)`, `ForumChannelTopics`, `managedForumTopicListHoles` | `getForumTopics` pages, `updateForumTopic*` | the first 10 topics |
| `engine.peers` folders | `updateChatFolders`, `createChatFolder`, … | `folderTabs()` |
| `engine.peers` topic commands | `createForumTopic`, `editForumTopic`, `toggleForumTopicIs*` | none |
| `engine.data` peers | `getChat`, `getUser`, updates | `chat(id)`, `chats(ids)` |

## 7. What the stage builds (built on 2026-12-05 with the answers of §9)

- **`AccountStore`** in `core:telegram:impl`, written anew (§9.1), the approved name for the old `ChatStore`.
  - One ordered fold of the account's updates, as TelegramCore's `AccountStateManager`. The state is split by area,
    as Postbox's tables are: peers (chats, users, basic groups, supergroups, secret chats), chat lists (order, folders,
    counts), forum topic lists, chat activity, active stories, scope notification settings and options.
  - One reducer per area, applied in a fixed order: the chat lists read a chat's old positions before the chats'
    reducer replaces them.
  - Every `updateChat*` of TDLib 1.8.71 goes into its `Chat`, as TDLib's getting-started guide asks. Edits of the last
    message (content, edit, interaction info, pin, opening, mention, reactions, fact check, suggested post, a send that
    succeeded or failed) are applied to it, since TDLib sends no `updateChatLastMessage` for them.
  - File progress stays out, for stage 6.
  - `UpdateCoverageTest` moved with it: every update type of the TDLib version has to be considered.
- **A forum's topic list**, as iOS's `ForumChannelTopics` and Desktop's `Data::Forum`:
  - pages of `getForumTopics` fill it (20 first, then 100), merged as iOS's `mergedMessageHistoryThreadData`: what
    this client saw after the page was asked stays;
  - pinned topics first, then TDLib's order, recomputed after a new last message or draft with TDLib's own formula
    (`ForumTopic::get_forum_topic_order`);
  - `updateForumTopicInfo`, `updateForumTopic` and new messages keep it current;
  - what TDLib changes without sending (a topic it never sent, a read that leaves messages unread, a deleted last
    message) marks the topic stale, and `ManagedForumTopics` asks for it again with `getForumTopic`.
- **Repositories in `core:telegram:api`** (§9.2):
  - `messages.ChatListRepository`: `chatList`, `loadMore`, `archive`, `forumTopicList`, `loadMoreForumTopics`,
    `chatListEntries`, `loadStories`, `markAllChatsAsRead`, `togglePeersUnreadMark`;
  - `messages.ChatSearchRepository`, as before;
  - `peers.PeerRepository`: a chat, user, basic group or supergroup, asked from TDLib when the store lacks it;
  - `peers.ChatFolderRepository`: `folders: StateFlow<ChatFolders?>` with TDLib's chat and message counts, then
    creating, editing, deleting and reordering folders;
  - `peers.ForumRepository`: creating, editing, closing, hiding, pinning and removing topics.
- **One row type** (§9.3): `ChatListEntry` has an optional `topic`; a topic's row is its forum's chat with it.
- **`ChatListFill`** (§9.4), iOS's `managedChatListHoles`: after sign-in, every list without TDLib's count is loaded to
  its 404, one list at a time.
- **The badges** take TDLib's counts; what they show stays the UI's choice
  ([folders-and-badges.md](../folders-and-badges.md) §8). `feature:chats:impl` keeps today's numbers.
- **Removed:** `feature:chats:{domain,data}`. `feature:chats` keeps `api` and `impl`.

**Not in this stage:** messages (stage 5), files and the image loader (stage 6), background work (stage 7), the
screens of a forum's topics and of folder editing.

## 8. Open for the developer

1. **The store and its reducers:** move them as they are, with the approved names (`AccountStore`), or write them anew.
   They are TDLib's updates folded into state, with no iOS counterpart, and tests pin them.
2. **The repositories' split:** iOS's parts as above, or fewer.
3. **A forum's topics:** iOS's one item type for chats and topics, or a type of their own.
4. **The background pass:** load every list once after a sign-in, as Desktop always and iOS once there are folders, or
   only as the screen scrolls, as Telegram X.

## 9. The developer's answers (2026-12-05)

1. **The store:** written anew. The old `ChatStore` and its reducers are only read to compare.
2. **The split:** iOS's parts: `ChatListRepository`, `ChatFolderRepository`, `ForumRepository`, `PeerRepository` and
   `ChatSearchRepository`.
3. **Topics:** one row type, as iOS. A topic's row is the forum's chat with its `ForumTopic`.
4. **The background pass:** every list TDLib hasn't counted is loaded once (`ChatListFill`).
