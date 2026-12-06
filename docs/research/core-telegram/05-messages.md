# Stage 5 of `core:telegram`: messages (history and sending)

Read on 2026-12-06:

- Telegram for iOS `4334a02` (2026-11-30);
- Telegram X `e220807` (2026-12-03);
- TDLib 1.8.71 `fb93d53`.

Line numbers are those commits'. Kotogram's chat screen was looked at only to compare: it shows no messages yet.

## 1. Telegram for iOS (TelegramCore, Postbox, TelegramUI)

- **A chat's history is a window.** The chat screen asks `AccountViewTracker` for a `MessageHistoryView` around an
  anchor (`ChatHistoryViewForLocation.swift:39-354`):
  - at first, around the message of interest: the saved scroll position, the first unread, or the end
    (`AccountViewTracker.swift:2184`);
  - when scrolling, around a message's index (`.Navigation`, `:2280`);
  - when jumping, around a message id (`.InitialSearch`, `.Scroll`, `:2271`).
  - The window holds 40 messages (`ChatHistoryViewForLocation.swift:485-496`). The screen asks for a new window as it
    scrolls; the window itself doesn't grow.
- **What a window carries** (`MessageHistoryView.swift:1287-1306`): its entries, `earlierId` and `laterId`, holes on
  either side, `maxReadIndex` and the read states, `isLoading` and `isLoadingEarlier`.
- **Holes.** Postbox keeps the messages; what it lacks is a hole. `managedMessageHistoryHoles` fills a window's holes
  from the server (`ManagedMessageHistoryHoles.swift:258-278`).
- **Rows.** TelegramUI turns a window into `ChatHistoryEntry`s: messages, albums as one group, the unread separator,
  and more (`ChatHistoryEntry.swift`, `ChatHistoryEntriesForView.swift`). That is the UI's job, not TelegramCore's.
- **Threads.** A forum topic or a reply thread is the same window with a `threadId` (`ChatLocation`),
  `ReplyThreadHistory.swift`.
- **Reading.** While a chat is on screen, `installInteractiveReadMessagesAction` marks what arrives as read
  (`InstallInteractiveReadMessagesAction.swift:6-148`); scrolling calls `applyMaxReadIndexInteractively`
  (`TelegramEngineMessages.swift:247`).
- **Sending.**
  - `enqueueOutgoingMessage(to:replyTo:threadId:storyId:content:silentPosting:scheduleTime:sendPaidMessageStars:)`
    (`TelegramEngineMessages.swift:549`) and the older `enqueueMessages(account:peerId:messages:)`
    (`EnqueueMessage.swift:172-174, 774`) write the message into Postbox as outgoing.
  - `PendingMessageManager` takes it from there: it uploads media, sends, retries, and reports `pendingMessageCount`
    per peer and `pendingMediaUploads` progress (`PendingMessageManager.swift:238-260`).
  - `resendMessages` (`EnqueueMessage.swift:858`).
- **Editing and deleting.** `requestEditMessage`, `deleteMessagesInteractively`, `clearHistoryInteractively`,
  `markMessageContentAsConsumedInteractively` (`TelegramEngineMessages.swift:356-457`).

## 2. Telegram X

- `MessagesLoader` loads around an anchor, first from the local database (`only_local`), then from the server
  (`MessagesLoader.java:1157-1161`).
- Pages are 50 or 19 messages; around a message, 19 newer ones are added (`offset` −19); at the bottom, −30
  (`:64-71`). More is loaded at the top or the bottom into the same list (`MODE_MORE_TOP`, `MODE_MORE_BOTTOM`,
  `:73-75, 506-514`).
- The first unread comes from the chat's `lastReadInboxMessageId` (`:1323-1337`).

## 3. TDLib 1.8.71

- **History is TDLib's.** It keeps the messages in its database; the app asks for a page:
  - `getChatHistory(chat_id, from_message_id, offset, limit, only_local)`: newest first. A negative `offset` adds newer
    messages, so a page can sit around a message (`td_api.tl:13358-13367`);
  - `getForumTopicHistory` for a topic, `getMessageThreadHistory` for a reply thread, and the Saved Messages and direct
    messages topics' own (`:14327, 13378, 13236, 13174`).
- **A chat must be opened.** `openChat` and `closeChat`: in supergroups and channels, updates come only for opened
  chats (`:14903-14909`).
- **Reading.** `viewMessages(chat_id, message_ids, source, force_read)` marks what is shown as read
  (`:14911-14919`).
- **Sending is TDLib's too.** `sendMessage` (`:13797`) puts the message into the history at once with
  `messageSendingStatePending`; TDLib uploads, sends and retries, and sends it again after a restart. It ends with
  `updateMessageSendSucceeded` or `updateMessageSendFailed` (`messageSendingStateFailed` says whether it can be retried,
  `:3822-3832`). `resendMessages` (`:13852`), `sendMessageAlbum`, `forwardMessages`.
- **Editing and deleting.** `editMessageText` and its kin, `deleteMessages` (`:13883-13909`), `setChatDraftMessage`,
  `sendChatAction`.
- **What changes a message:** `updateNewMessage`, `updateMessageSendSucceeded`, `updateMessageSendFailed`,
  `updateMessageContent`, `updateMessageEdited`, `updateMessageInteractionInfo`, `updateMessageIsPinned`,
  `updateDeleteMessages` and the rest that `AccountStore` already applies to last messages.

## 4. What maps to what

| iOS | TDLib | Kotogram |
|---|---|---|
| Postbox's messages, holes | the message database, `getChatHistory` | nothing yet |
| `MessageHistoryView` around an anchor | a page around `from_message_id` | — |
| `managedMessageHistoryHoles` | `getChatHistory` with `only_local` false | — |
| `installInteractiveReadMessagesAction` | `openChat`, `viewMessages` | — |
| `enqueueOutgoingMessage`, `PendingMessageManager` | `sendMessage` | — |
| `pendingMessageCount` (background tasks) | pending messages in the updates | stage 7 |

## 5. What the stage builds (built on 2026-12-06 with the answers of §7)

- **`MessageHistoryRepository.messageHistory(chatId, topicId, anchor, count)`**, the history half of
  `AccountViewTracker` (§7.1):
  - a window of a chat, a forum topic, a reply thread, or a topic of Saved Messages or of a channel's direct messages;
  - around `MessageHistoryAnchor.Unread` (the last read message, when there are unread ones), `UpperBound` or
    `Message(id)`, as Postbox's `HistoryViewInputAnchor`;
  - `MessageHistoryView`: the messages newest first, the anchor, `hasEarlier`, `hasLater`, `isLoading` and the read
    ids;
  - TDLib's short pages are asked again until the window is full, as Telegram X does. The window knows it reached
    the end from the last message of the chat, topic or thread;
  - while collected the chat is open (`openChat`, counted across windows), and the updates keep the window current:
    new messages at its end, sends that succeeded or failed, edits, deletions, read states;
  - reading as iOS's `installInteractiveReadMessagesAction` (§7.4): what arrives at the end is viewed at once while
    the app is in front, or when it comes back. What is on screen is the screen's to view.
- **`MessagesRepository`**, TDLib's commands as they are (§7.2): `sendMessage`, `resendMessages`, `editMessageText`,
  `deleteMessages`, `forwardMessages`, `viewMessages`, `setChatDraftMessage`, `sendChatAction`.
- **`pendingMessageCount`**, iOS's: messages being sent per chat, from TDLib's updates. TDLib announces a send it
  resumes after a restart with `updateNewMessage` too (`MessagesManager.cpp:35906-35913`), so nothing is missed.
- **The window lives only while collected**, outside `AccountStore`.
- **Not in this stage:** media sending and upload progress (stage 6), keeping sends alive in the background (stage 7),
  the chat screen itself (after `core:telegram`), reactions, polls and inline bots.

## 6. Open for the developer (answered in §7)

1. **The window's shape:** iOS's fixed window that the screen moves to a new anchor, or Telegram X's one list that grows
   at the top and the bottom.
2. **Sending's shape:** iOS's `enqueueOutgoingMessage` with TDLib's `InputMessageContent` as the content, or TDLib's
   `sendMessage` as it is.
3. **The stage's scope:** text and what goes with it now (history, reading, sending, editing, deleting, forwarding,
   drafts, typing), and media with its upload progress in the files' stage; or media now too.
4. **Reading:** as iOS, everything shown while the chat is on screen and the app in front is read at once; or only
   what the user scrolled past.

## 7. The developer's answers (2026-12-06)

1. **The window:** iOS's. A fixed window around an anchor (the message of interest, a message, the end); the screen
   moves the anchor.
2. **Sending:** TDLib's `sendMessage` as it is, not iOS's `enqueueOutgoingMessage`.
3. **The scope:** text and what goes with it now (history of a chat, a topic or a thread, opening and reading, sending
   and resending, editing, deleting, forwarding, drafts, typing, the count of messages being sent); media with its
   upload progress in the files' stage.
4. **Reading:** iOS's. While the chat is on screen and the app in front, what is shown and what arrives is read at once.
