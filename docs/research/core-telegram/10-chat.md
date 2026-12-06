# Stage 10 of `core:telegram`: everything one does in a chat

Read on 2026-12-06:

- Telegram for iOS `4334a02` (2026-11-30), its `TelegramEngine` parts' public functions;
- TDLib 1.8.71 `fb93d53`, `td_api.tl`.

The developer's list: secret chats; sending gifts, video notes, voice notes, GIFs, stickers, locations, contacts; and
the chats' methods. Line numbers are those commits'. [I] marks what is inferred and not read in full.

## 1. Telegram for iOS

Five of `TelegramEngine`'s parts hold it. Their public functions: `Messages` 215, `Peers` 278, `Stickers` 56,
`Payments` 67, `Contacts` 16.

- **Sending** (`TelegramEngineMessages.swift`):
  - one entry, `enqueueOutgoingMessage(to:replyTo:threadId:storyId:content:…)` (`:549`): a voice note, a video note, a
    GIF and a sticker are all a file with its attributes; a location, a venue, a contact, a dice, a poll and a checklist
    are media of their own;
  - live locations: `requestEditLiveLocation` (`:380`), `requestCancelLiveLocation` (`:783`),
    `activeLiveLocationMessages` (`:805`). The loop that reads the device's location is `LiveLocationManager`, a module of
    its own outside TelegramCore (`submodules/LiveLocationManager`).
  - The voice note's waveform is made while recording, outside TelegramCore (`submodules/AudioWaveform`).
- **Stickers and GIFs** (`TelegramEngineStickers.swift`): `searchStickers` (`:43`), `searchGifs` (`:71`, through the GIF
  bot's inline results), `addStickerPackInteractively` (`:75`), `toggleStickerSaved` for favourites (`:147`),
  `isGifSaved` (`:252`), `addRecentlyUsedSticker` (`:334`), `availableReactions` (`:170`).
- **Secret chats:** `Peers.createSecretChat` (`TelegramEnginePeers.swift:326`), `terminateSecretChat` (`:696`),
  `setChatMessageAutoremoveTimeoutInteractively` (`:330`), `mostRecentSecretChat` (`:1362`);
  `Messages.addSecretChatMessageScreenshot` (`TelegramEngineMessages.swift:384`).
- **Gifts** (`TelegramEnginePayments.swift`): `cachedStarGifts` (`:164`), `buyStarGift` (`:211`),
  `checkCanSendStarGift` (`:223`), and converting, upgrading, transferring, reselling and auctions around them. They are
  paid with Stars.
- **Contacts** (`TelegramEngineContacts.swift`): `deleteContacts` (`:17`), `importContact` (`:47`),
  `addContactInteractively` (`:51`), `searchContacts` (`:109`).
- **The chats' methods** (`TelegramEnginePeers.swift`): joining (`joinChannel` `:612`, `joinChatInteractively` `:921`),
  leaving and deleting (`removePeerChat` `:675`), members (`channelMembers` `:557`, `addChannelMember` `:707`, bans
  `:519`, admins `:647`), invite links (`createPeerExportedInvitation` `:849` and kin), the title, description and photo
  (`:957`, `:961`, `:788`), pinning (`toggleItemPinned` `:905`), archiving (`updatePeersGroupIdInteractively` `:1387`),
  reports (`reportPeer` `:398-402`).
- **A message's actions** (`TelegramEngineMessages.swift`): reactions (`setMessageReactions` `:622`), polls
  (`requestMessageSelectPollOption` `:469`, `requestClosePoll` `:473`), pinned messages (`requestUpdatePinnedMessage`
  `:413`), links (`exportMessageLink` `:545`), translation (`translate` `:913`), transcription (`transcribeAudio`
  `:1044`), inline bots (`requestChatContextResults` `:680`), scheduled messages (`sendScheduledMessageNowInteractively`
  `:260`), search (`searchMessages` `:288`), clearing (`clearHistoryInteractively` `:368`), the unread mark
  (`togglePeerUnreadMarkInteractively` `:1294`).

## 2. TDLib 1.8.71

1114 functions in all.

- **Sending is `sendMessage` with an input content** (`td_api.tl:6785-7187`): `inputMessageVoiceNote` (`inputVoiceNote`
  with the duration and the waveform's bytes, `:6841`), `inputMessageVideoNote` (`inputVideoNote` with its length,
  `:6834`), `inputMessageAnimation`, `inputMessageSticker`, `inputMessageLocation`, `inputMessageLiveLocation`
  (`liveLocation`, `:7119`), `inputMessageVenue`, `inputMessageContact`, `inputMessageDice`, `inputMessagePoll`,
  `inputMessageChecklist`, `inputMessageStory`. A live location is moved with `editMessageLiveLocation` (`:13918`).
- **Secret chats:** `createNewSecretChat(user_id)` answers the chat (`:15040`), `closeSecretChat`, `getSecretChat`,
  `updateSecretChat` (`:12048`), `setChatMessageAutoDeleteTime`.
- **Gifts:** `getAvailableGifts` (`:17187`), `sendGift(gift_id, owner_id, text, is_private, pay_for_upgrade)` (`:17200`),
  `canSendGift`, `getReceivedGifts`, and some forty more (upgrades, transfers, resale, collections, auctions). Stars:
  `getStarPaymentOptions`, `getStarTransactions`.
- **Stickers and GIFs:** `getInstalledStickerSets`, `getStickerSet`, `getRecentStickers`, `addRecentSticker`,
  `getFavoriteStickers`, `addFavoriteSticker`, `searchStickers`, `getStickers`, `getSavedAnimations`,
  `addSavedAnimation`, `removeSavedAnimation`; a GIF search is `getInlineQueryResults` of the GIF bot.
- **Contacts:** `getContacts`, `searchContacts`, `importContacts`, `addContact`, `removeContacts`,
  `changeImportedContacts`, `clearImportedContacts`.
- **The chats' methods:**
  - joining, leaving, deleting: `joinChat`, `joinChatByInviteLink`, `leaveChat`, `deleteChat`, `deleteChatHistory`;
  - members: `getChatMember`, `searchChatMembers`, `getSupergroupMembers`, `addChatMember(s)`, `setChatMemberStatus`,
    `banChatMember`, `getChatAdministrators`, `transferChatOwnership`;
  - invite links and join requests: `createChatInviteLink`, `editChatInviteLink`, `getChatInviteLinks`,
    `getChatJoinRequests`, `processChatJoinRequest(s)`;
  - the chat's settings: `setChatTitle`, `setChatPhoto`, `setChatDescription`, `setChatPermissions`,
    `setChatSlowModeDelay`, `setChatMessageAutoDeleteTime`, `setChatAvailableReactions`, `setChatBackground`;
  - in the list: `toggleChatIsPinned`, `addChatToList` (archiving), `toggleChatIsMarkedAsUnread`,
    `readAllChatMentions`, `readAllChatReactions`;
  - blocking and reports: `setMessageSenderBlockList`, `getBlockedMessageSenders`, `reportChat`;
  - creating: `createPrivateChat`, `createNewBasicGroupChat`, `createNewSupergroupChat`.
- **A message's actions:** reactions (`addMessageReaction`, `removeMessageReaction`, `setMessageReactions`,
  `getMessageAvailableReactions`, `getMessageAddedReactions`), polls (`setPollAnswer`, `stopPoll`, `addPollOption`),
  checklists (`markChecklistTasksAsDone`, `addChecklistTasks`), pinned messages (`pinChatMessage`, `unpinChatMessage`,
  `unpinAllChatMessages`, `getChatPinnedMessage`), links (`getMessageLink`, `getMessageLinkInfo`), translation
  (`translateText`, `translateMessageText`), speech (`recognizeSpeech`, `rateSpeechRecognition`), scheduled messages
  (`getChatScheduledMessages`, `editMessageSchedulingState`), search (`searchChatMessages`), viewers
  (`getMessageViewers`), inline bots (`getInlineQueryResults`, `sendInlineQueryResultMessage`), bot buttons
  (`getCallbackQueryAnswer`).

## 3. Kotogram now, for comparison

- `MessagesRepository` (stages 5 and 6) is TDLib's commands as they are: `sendMessage` takes any input content, so voice
  and video notes, GIFs, stickers, locations and contacts can already be sent; also `sendMessageAlbum`,
  `resendMessages`, `editMessageText`, `deleteMessages`, `forwardMessages`, `viewMessages`, `setChatDraftMessage`,
  `sendChatAction`, and the count of messages being sent.
- `AccountStore` keeps the secret chats (`PeersReducer`, `updateSecretChat`).
- `stickers` has only `CustomEmojiRepository`.
- Nothing yet for sticker and GIF sources, live locations, contacts, gifts, the chats' methods, or a message's actions.

## 4. Not `core:telegram`'s

- Recording a voice note (the microphone and its waveform) and a video note (the camera): iOS keeps them outside
  TelegramCore (§1); TDLib only takes the finished file, the duration and the waveform.
- The device's location for a live location (iOS's `LiveLocationManager`) and the device's address book for contacts.
- These go to the shell or a media module, with the chat screen [I].

## 5. A proposal: the stage in parts

The list covers most of TelegramCore's `Messages` and `Peers`. As one commit it would be the largest stage by far.
In parts, each researched further and committed on its own:

1. **What a chat sends** (`Messages`, `Stickers`, `Contacts`): sticker and GIF sources (sets, recent, favourites, saved
   GIFs, search), live locations (start, move, stop, the active ones), contacts, dice, polls and checklists. The sends
   themselves are `sendMessage`.
2. **Secret chats** (`Peers`): creating and closing, the self-destruct timer, the screenshot notice, the key's picture.
3. **A message's actions** (`Messages`): reactions, pinned messages, polls' answers, links, translation, transcription,
   scheduled messages, search in a chat, viewers, inline bots.
4. **The chats' methods** (`Peers`): joining, leaving, deleting, clearing; pinning, archiving, the unread mark; members
   and admins; invite links and join requests; the chat's settings; blocking and reports; new groups and channels.
5. **Gifts** (`Payments`): available gifts, sending, received gifts and what can be done with them. They are paid in
   Stars, and buying Stars is a payment through the store or a bot.

## 6. Open for the developer

1. **The cut:** the parts of §5 in that order, one commit each; another order; or everything at once.
2. **The repositories:** iOS's parts as wide repositories (`MessagesRepository` growing, one for the chats' methods,
   `StickersRepository`, `ContactsRepository`, `PaymentsRepository`); or narrow ones by area, as `peers` was split
   (reactions, live locations, members, invite links, secret chats, …). TDLib's request names as stages 5, 8 and 9.
3. **Gifts:** in this stage with what Stars need, or later with payments.
4. **The device's side** (recorders, the location, the address book): with the chat screen, or now in the shell.

## 7. The developer's answers (2026-12-06)

1. **The cut:** §5's parts in that order, one commit each; each part is researched further and its debatable points are
   asked before it is written.
2. **The repositories:** narrow ones by area, as `peers` was split and as TelegramCore's files lie; TDLib's request names.
3. **Gifts:** in this stage (part 5), without buying Stars: the available gifts, sending with the Stars one has, the
   received gifts and what can be done with them, the balance. Buying Stars comes with payments.
4. **The device's side** (recorders, the waveform, the location, the address book): with the chat screen. This stage is
   `core:telegram` only: what to send, what to update, which live locations are active.

## 8. Part 1: what a chat sends

- **iOS keeps local copies in step and the screens read views.** Recent stickers, saved stickers and saved GIFs are
  Postbox's ordered lists, kept in step by managed operations (`State/ManagedRecentStickers.swift`,
  `ManagedSynchronizeSavedStickersOperations.swift`, `ManagedSynchronizeSavedGifsOperations.swift`,
  `ManagedSynchronizeInstalledStickerPacksOperations.swift`). A GIF search is the GIF bot's inline results
  (`TelegramEngineStickers.swift:71`).
- **TDLib keeps the copies and sends ids** (`td_api.tl:12250-12266`): `updateInstalledStickerSets` (the sets' ids by
  sticker type), `updateRecentStickers` and `updateFavoriteStickers` (file ids), `updateSavedAnimations` (file ids),
  `updateTrendingStickerSets` (the sets themselves). The stickers come from `getRecentStickers`, `getFavoriteStickers`,
  `getSavedAnimations`, `getInstalledStickerSets`, `getStickerSet`.
- **A GIF search** goes through the bot `getOption("animation_search_bot_username")` names, with `getInlineQueryResults`
  and `sendInlineQueryResultMessage`; `updateAnimationSearchParameters` gives the provider's name and suggested emojis
  (`:12428-12431`).
- **Live locations:** `updateActiveLiveLocationMessages` gives the account's active ones (`:12364`);
  `editMessageLiveLocation` moves one, and a null location stops it (`:13912-13918`).
- **Dice:** `updateDiceEmojis` gives the emojis a dice can be (`:12415`); the dice is `sendMessage` with
  `inputMessageDice`.
- **Polls and checklists:** `setPollAnswer`, `stopPoll`, `addPollOption`, `deletePollOption` (`:14575-14609`),
  `addChecklistTasks`, `markChecklistTasksAsDone` (`:14616-14623`); `updatePoll` changes a poll.
- **Contacts:** `getContacts`, `searchContacts`, `addContact`, `importContacts`, `removeContacts` (`:16310-16325`),
  `changeImportedContacts`, `clearImportedContacts`; a user's `is_contact` changes in `updateUser`;
  `updateContactCloseBirthdays` (`:12446`).

**A proposal (own design, after iOS's parts):**

- `stickers.StickersRepository`: the installed sets by type, recent and favourite stickers, trending sets and the dice's
  emojis as views; searching stickers and emojis, emoji categories, a set, installing and archiving, adding and removing
  recent and favourite stickers.
- `stickers.AnimationsRepository`: saved GIFs as a view, saving and removing one, the search through the GIF bot with the
  provider's parameters.
- `messages.LiveLocationRepository`: the active live locations as a view; moving and stopping one.
- `contacts.ContactsRepository`: the contacts as a view; searching, adding, importing, removing, the imported ones, close
  birthdays.
- `messages.PollRepository`: answering, stopping, adding and removing options; a checklist's tasks.

**The developer's answers (part 1, 2026-12-06):**

1. Saved GIFs and the GIF search go inside `StickersRepository`, as iOS's `TelegramEngine.Stickers`; the other four as
   proposed: `LiveLocationRepository`, `ContactsRepository`, `PollRepository` (with checklists).
2. Lists as live views, as iOS's: when TDLib's update brings new ids, the list is asked again and given as a
   `StateFlow`.
3. The contacts as a view of the store, as iOS's contacts view: `getContacts` once, so TDLib sends every user, then the
   store's users with `is_contact`.

**Built (part 1, 2026-12-06):**

- `stickers.StickersRepository`: recent and favourite stickers, saved GIFs, the dice's emojis and the GIF search's
  parameters as views; the installed and trending sets by sticker type as flows; TDLib's requests for a set, sticker
  suggestions and search, trending and archived sets, installing, archiving and reordering sets, recent and favourite
  stickers, emoji search and categories, saving and removing GIFs; `searchGifs` asks the bot
  `animation_search_bot_username` names (iOS's `searchGifs`). Recent stickers are the ordinary ones, not those attached to
  photos.
- `messages.LiveLocationRepository`: TDLib's active live locations as a view; `editMessageLiveLocation`, a null location
  stopping one.
- `messages.PollRepository`: answering, stopping, adding and removing options, the voters, a checklist's tasks.
- `contacts.ContactsRepository`: the store's users TDLib marks as contacts, close birthdays; searching, adding, importing,
  changing and clearing imported contacts, removing. `ManagedContacts` asks for the contacts once after sign-in.
- `MessagesRepository.sendInlineQueryResultMessage`, to send a found GIF.
- `AccountStore` keeps the stickers' ids, the trending sets, the dice's emojis, the GIF search's parameters, the active
  live locations, the close birthdays and the GIF bot's username.

## 9. Part 2: secret chats

- **iOS:** `Peers.createSecretChat` (`TelegramEnginePeers.swift:326`), `terminateSecretChat` (`:696`, optionally asking
  the partner to remove the history), `mostRecentSecretChat` (`:1362`: the user's latest secret chat, opened instead of a
  new one), `setChatMessageAutoremoveTimeoutInteractively` (`:330`, the self-destruct timer, any chat's);
  `Messages.addSecretChatMessageScreenshot` (`TelegramEngineMessages.swift:384`). The key's picture is a UI module of its
  own, `submodules/EncryptionKeyVisualization`; Telegram X draws it in `EncryptionKeyDrawable.java`.
- **TDLib 1.8.71:**
  - `createNewSecretChat(user_id)` answers the new chat (`td_api.tl:15040`); `createSecretChat(secret_chat_id)` answers
    an existing one's chat; `closeSecretChat` (`:17131`); `getSecretChat` (`:12945`); `updateSecretChat`;
  - `secretChat` (`:3588-3598`): the partner, the state (pending, ready, closed), whether it is outbound, the layer, and
    `key_hash`: 36 bytes whose 2-bit groups are the pixels of a 12×12 picture in four colours, or the first 32 as hex;
  - the self-destruct timer is `setChatMessageAutoDeleteTime` (`:15173`, any chat), with
    `updateChatMessageAutoDeleteTime`; a self-destructing photo or video starts its timer when opened,
    `openMessageContent` (`:14925`) and `updateMessageContentOpened`;
  - **no request sends a screenshot notice any more:** `td_api.tl` has none, though `SecretChatActor` still can
    (`SecretChatActor.h:128`). An incoming notice is a `messageScreenshotTaken`.
- **Kotogram now:** `AccountStore` keeps the secret chats (`PeersReducer`); nothing else.
- **A proposal:** `peers.SecretChatRepository`: a secret chat by id as a flow from the store, `mostRecentSecretChat` as
  iOS's, `createNewSecretChat`, `createSecretChat`, `closeSecretChat`. The key's picture goes with the UI, as iOS's and
  Telegram X's.

**The developer's answers (part 2, 2026-12-06):** the self-destruct timer goes to part 4 (a chat's settings) and
`openMessageContent` to part 3 (a message's actions), as iOS keeps them in `Peers` and `Messages`;
`SecretChatRepository` holds only the secret chats. `mostRecentSecretChat` as iOS's.

**Built (part 2, 2026-12-06):** `peers.SecretChatRepository`: a secret chat by id from the store; `mostRecentSecretChat`,
iOS's (the user's secret chat that isn't closed and stands highest in a chat list); `createNewSecretChat`,
`createSecretChat`, `closeSecretChat`. Not built: the key's picture (with the UI); screenshot notices (TDLib has no
request for them).

## 10. Part 3: a message's actions

- **iOS** (`TelegramEngineMessages.swift`): reactions (`setMessageReactions` `:622`, `sendStarsReaction` and kin),
  pinned messages (`requestUpdatePinnedMessage` `:413`, `requestUnpinAllMessages`), polls (part 1), links
  (`exportMessageLink` `:545`), translation (`translate` `:913`), transcription (`transcribeAudio` `:1044`), inline bots
  and bot buttons (`requestChatContextResults` `:680`, `requestMessageActionCallback`), scheduled messages
  (`sendScheduledMessageNowInteractively` `:260`; the list is a history view of the scheduled namespace), search
  (`searchMessages` `:288`), read statistics (`messageReadStats`), consuming content
  (`markMessageContentAsConsumedInteractively`).
- **TDLib 1.8.71** (`td_api.tl`):
  - reactions: `addMessageReaction`, `removeMessageReaction`, `setMessageReactions`, `getMessageAvailableReactions`,
    `getMessageAddedReactions`, `setDefaultReactionType`, `getEmojiReaction`, `clearRecentReactions`
    (`:14419-14497`); `updateActiveEmojiReactions`, `updateDefaultReactionType`, `updateAvailableMessageEffects`
    (`:12343-12351`); paid reactions are Stars (`addPendingPaidMessageReaction` and kin);
  - pinned messages: `pinChatMessage`, `unpinChatMessage`, `unpinAllChatMessages` (`:15298-15309`),
    `getChatPinnedMessage` (`:12975`), `updateMessageIsPinned` (`:11704`);
  - links: `getMessageLink` (`:13628`), `getMessageLinkInfo` (`:13637`);
  - translation: `translateText`, `translateMessageText` (`:13684-13698`);
  - speech: `recognizeSpeech`, `rateSpeechRecognition` (`:13760-13766`), the text arriving in the voice note's
    content; `updateSpeechRecognitionTrial` (`:12404`);
  - scheduled messages: `getChatScheduledMessages` (`:13559`), `editMessageSchedulingState` (`:14036`, a null state sends
    now); sending with `messageSendOptions.scheduling_state`;
  - search: `searchChatMessages` (`:13405`), `searchMessages` (`:13418`), `searchSecretMessages`,
    `getChatMessageCount`, `getChatMessageCalendar` (`:13534-13541`);
  - one message: `getMessageProperties` (`:12992`, what can be done with it), `getRepliedMessage` (`:12971`),
    `getMessageViewers`, `getMessageReadDate` (`:13008-13014`), `openMessageContent` (`:14925`, part 2's choice),
    `editMessageCaption`, `editMessageMedia` (`:13934-13942`);
  - bots: `getInlineQueryResults`, `getCallbackQueryAnswer` (`:14797`).
- **Kotogram now:** `MessagesRepository` (TDLib's commands, stage 5), `PollRepository` (part 1), `ChatSearchRepository`
  (chats, not messages).
- **A proposal (narrow, after iOS's files):**
  - `messages.ReactionRepository`: the active emoji reactions, the default reaction and the message effects as views;
    TDLib's reaction requests;
  - `messages.PinnedMessageRepository`: pinning, unpinning, unpinning all, the chat's pinned message;
  - `messages.TranslationRepository` and `messages.TranscriptionRepository` (speech recognition and its trial);
  - `messages.ScheduledMessageRepository`: a chat's scheduled messages, rescheduling, sending now;
  - `messages.MessageSearchRepository`: searching in a chat and everywhere, counts and the calendar;
  - `messages.InlineBotRepository`: inline results and bot buttons' answers;
  - `MessagesRepository` grows by TDLib's one-message requests: properties, the replied message, links, viewers, the
    read date, opening content, editing a caption or media.

**The developer's answers (part 3, 2026-12-06):** the narrow repositories as proposed, with TDLib's request names, and
the one-message requests in `MessagesRepository`; a chat's scheduled messages as a live view, as iOS's; paid reactions
with gifts in part 5, where the Stars are.

**Built (part 3, 2026-12-06):**

- `ReactionRepository`: the active emoji reactions, the default reaction and the message effects as views from the
  store (iOS keeps the last two in `TelegramEngine.Stickers`); TDLib's reaction requests and `getMessageEffect`.
- `PinnedMessageRepository`, `TranslationRepository`, `MessageSearchRepository` (`searchChatMessages`,
  `searchMessages`, `searchSecretMessages`, counts, the calendar), `InlineBotRepository`: TDLib's requests.
- `TranscriptionRepository`: `recognizeSpeech`, `rateSpeechRecognition` and the trial as a view
  (`updateSpeechRecognitionTrial`); the text arrives in the voice note's content, so the history shows it.
- `ScheduledMessageRepository.scheduledMessages(chatId)`: after iOS's `scheduledMessagesViewForLocation`
  (`AccountViewTracker.swift:2087`), TDLib's `getChatScheduledMessages` once, then its updates applied: TDLib 1.8.71
  reports a scheduled message sent or deleted by the server as `updateDeleteMessages`
  (`on_update_delete_scheduled_messages`) and syncs the list through `updateNewMessage` and `updateDeleteMessages`
  (`on_get_scheduled_server_messages`). `editMessageSchedulingState` with no state sends one now.
- `MessagesRepository`: `getMessageProperties`, `getRepliedMessage`, `getMessageLink`, `getMessageLinkInfo`,
  `getMessageViewers`, `getMessageReadDate`, `openMessageContent`, `editMessageCaption`, `editMessageMedia`.

## 11. Part 4: the chats' methods

- **iOS** (`TelegramEngine/Peers`, one file per area): `UpdatePeerInfo` and `PeerPhotoUpdater` (title, description,
  colours, emoji status, photo); `UpdateCachedPeerData` (`fetchAndUpdateCachedPeerData`: a peer's full data, kept in
  Postbox and asked for when missing); settings spread over `SlowMode`, `CopyProtection`, `AutoTranslate`,
  `ChannelHistoryAvailabilitySettings`, `ToggleChannelSignatures`, `ChannelSendRestriction`, `AntiSpam`,
  `ManageChannelDiscussionGroup`, `UpdateGroupSpecificStickerset`, `ChannelBlacklist` and
  `setChatMessageAutoremoveTimeoutInteractively` (`TelegramEnginePeers.swift:330`); members in `AddPeerMember`,
  `RemovePeerMember`, `ChannelMembers`, `ChannelParticipants`, `PeerAdmins`, `ChannelOwnershipTransfer`,
  `SearchGroupMembers`, `JoinChannel`, `RemovePeerChat` (`removePeerChat`, `getFutureCreatorAfterLeave`); links in
  `InvitationLinks` and `JoinLink`; creation in `CreateGroup`, `ChannelCreation`, `ConvertGroupToSupergroup`; reports
  in `ReportPeer` (`reportPeer`, `reportPeerPhoto`, `dismissPeerStatusOptions`); usernames in `AddressNames`; the
  admin log in `ChannelAdminEventLogs`; `ChannelRecommendation`, `GroupsInCommon`; send-as (`sendAsAvailablePeers`,
  `updatePeerSendAsPeer`, `:1312-1316`); pinning (`TogglePeerChatPinned`) and archiving
  (`updatePeersGroupIdInteractively`, `:1387`). Clearing history is in `Messages` (`clearHistoryInteractively`).
- **Telegram Desktop** (`SourceFiles/api`): the same lines, `api_chat_participants`, `api_invite_links`,
  `api_chat_invite`, `api_peer_photo`, `api_peer_colors`, `api_report`, `api_user_names`, `api_self_destruct`.
- **Telegram X:** `TdlibCache` keeps the full infos TDLib sends (`updateUserFullInfo`, `updateBasicGroupFullInfo`,
  `updateSupergroupFullInfo`, `Tdlib.java:10348-10390`) and asks `getUserFullInfo` when one is missing
  (`TdlibCache.java:1111-1125`).
- **TDLib 1.8.71** has about 150 chat requests. Besides those this part would take, it has video chats and group
  calls, stories on a chat's page, boosts, statistics, revenue and affiliate programs, business chats and links,
  communities, channels' direct-messages topics, welcome messages, chat folder links, paid messages and subscription
  links, blocked senders and sponsored messages.
- **Kotogram now:** `PeerRepository` (chats, users and groups from the store, no full info), `ChatListRepository`
  (lists, marking read and unread), `ChatSearchRepository` (local and server search, recently found),
  `ChatFolderRepository`, `ForumRepository`, `NotificationSettingsRepository`, `SecretChatRepository`.
- **A proposal (narrow, after iOS's files):**
  - `PeerRepository`: full info views (`userFullInfo`, `basicGroupFullInfo`, `supergroupFullInfo`), the store keeping
    what TDLib sends and asking once when it has none, as iOS's cached peer data and Telegram X's cache;
  - `PeerInfoRepository`: title, photo, description, colours, emoji status, location (the background and the theme
    went to stage 13's `ThemesRepository`, as iOS keeps them in `Themes`);
  - `ChatSettingsRepository` (my name: iOS spreads these over ten files): permissions, slow mode, reactions, the
    auto-delete and self-destruct timer, protected content, translation, topics view, silent sending, the
    supergroup's toggles, the discussion group, sticker sets;
  - `ChatMemberRepository`: joining and leaving, adding, banning, admin rights, ownership, members and admins;
  - `InviteLinkRepository`: links, their members and join requests, checking and joining by a link;
  - `ChatCreationRepository`: creating chats and groups, upgrading a group, deleting a chat;
  - `ReportRepository`, `AddressNameRepository` (usernames, iOS's name), `ChatEventLogRepository`;
  - existing parts grow: `ChatListRepository` (pinning, archiving), `ChatSearchRepository` (public search, top chats,
    similar and recommended chats, groups in common), `MessagesRepository` (clearing history, deleting by sender or
    date, reading all mentions and reactions, send-as).

**The developer's answers (part 4, 2026-12-06):** chat management as proposed, plus sponsored messages and the block
list; calls, stories, boosts and statistics with revenue, business, communities, folder links and paid features (part
5) get their own stages. The narrow repositories as proposed. Full info in the store, as iOS and Telegram X. The block
list live, as iOS's `BlockedPeersContext` and Telegram X's `SettingsBlockedController` (`:247-262`, `:374-395`).
Sponsored messages as TDLib's requests: TDLib sends no updates about them, so the chat screen keeps what it shows.

**Revised by the developer (2026-12-06):** the requests-only sponsored messages left iOS's pattern; they and every list
iOS keeps as a live context are live views from the store: sponsored messages (`AdMessagesHistoryContext`), members
(`ChannelMemberCategoryListContext`), invite links and join requests (`PeerExportedInvitationsContext`,
`PeerInvitationImportersContext`), the admin log (`ChannelAdminEventLogContext`), groups in common
(`GroupsInCommonContext`), recently found, top and recommended chats and similar channels (`recentlySearchedPeers`,
`recentPeers`, `recommendedChannels`). TDLib sends no updates for them, so, as iOS's contexts do
(`InvitationLinks.swift:868-1030`), a list opened by no one loads its first page afresh over what the store kept,
`loadMore…` appends the next without repeats, and this account's own actions edit it.

**Built (part 4, 2026-12-06):**

- `PeerRepository`: `userFullInfo`, `basicGroupFullInfo`, `supergroupFullInfo` from the store, asked once when missing,
  as the peers themselves; TDLib sends `updateUserFullInfo` on the first load too (`UserManager.cpp:10254-10272`).
- `PeerInfoRepository`, `ChatSettingsRepository` (with `setChatMessageAutoDeleteTime`, the self-destruct timer of
  secret chats too), `InviteLinkRepository`, `ChatCreationRepository`, `ReportRepository`, `AddressNameRepository`
  (the account's usernames too, as iOS's file), `ChatEventLogRepository` (`chatEventLog` live, by the last event),
  `messages.SponsoredMessageRepository` (chats, search and video ads): TDLib's requests, chat lists as ids as
  `ChatSearchRepository` gives them.
- The live lists share `PagedList` (api) and `PagedListLoader` (impl, in `AccountStore`): a view, `loadMore…`, local
  edits. Since 2026-12-07 a list leaves the store with its last viewer, as an iOS context goes with the screens that
  hold it (`PrivacyAndSecurityController` makes `BlockedPeersContext` and hands it to `blockedPeersController`); the
  next viewer loads its first page again. `InviteLinkRepository`: `chatInviteLinks` (a created, edited or revoked link moves between the active and
  revoked lists, iOS's `add`/`update`/`remove`; replacing the primary reloads the revoked list),
  `chatInviteLinkMembers`, `chatJoinRequests` (a processed request leaves, iOS's `update`).
- `ChatMemberRepository`: `supergroupMembers(supergroupId, filter)`; after joining, leaving, adding, banning, a new
  status or tag and a transfer, the member is asked again (`getChatMember`) and replayed into each list as iOS's
  `ChannelMemberCategoryListContext.replayUpdates` (`:349-470`): kept or added in front where the filter takes it,
  removed elsewhere; a list with a search query only keeps or removes. Basic groups' members come with their full
  info. `onlineMemberCount` from `updateChatOnlineMemberCount`.
- `messages.SponsoredMessageRepository.chatSponsoredMessages`: TDLib's answer for the chat in the store, asked on each
  view (TDLib keeps them for a while, as iOS's 5 minutes, `AdMessages.swift:151`); a reported message leaves and
  hidden ads clear every chat (iOS's `remove`, `:250`). A sponsored message is marked seen through `viewMessages`, once
  its whole text is shown.
- `privacy.BlockedPeersRepository`: `updateChatBlockList` adds or removes a sender by presence, as Telegram X, so a
  sender past the loaded pages leaves the count until a reload; this account's own blocking is applied after TDLib's
  answer, as iOS's context does, because TDLib reports `updateChatBlockList` only for chats it knows.
- `ChatListRepository` (pinning, `addChatToList` for the archive), `ChatSearchRepository` (live `recentlyFoundChats`,
  `topChats`, `chatSimilarChats`, `recommendedChats` and paged `groupsInCommon`; public search, recently opened chats),
  `MessagesRepository` (clearing history, deleting by sender or date, reading all mentions, reactions and poll votes,
  send-as).
- Not built: a guard bot's approval of a join (`chatJoinResultGuardBotApprovalRequired`, `getGuardBotWebAppUrl`,
  `updateChatJoinResult`) comes with Web Apps; subscription links and paid message prices with part 5.

## 12. Part 5: gifts and Stars, without buying Stars

- **iOS** (`TelegramEngine/Payments`): `Stars.swift` (the balance `StarsContext`, `StarsTransactionsContext`,
  `StarsSubscriptionsContext`, `sendStarsPaymentForm`, top-up options for buying), `StarGifts.swift` (the cached list of
  gifts, `ProfileGiftsContext` for a profile's gifts, `ResaleGiftsContext`, `CraftGiftsContext`; buying, converting,
  crafting, upgrading, transferring, NFT withdrawal), `StarGiftsCollections.swift`, `StarGiftsAuctions.swift`
  (`GiftAuctionContext`, `GiftAuctionsManager`), `StarGiftsOffers.swift`, `StarGiftOnchainOffer.swift` and
  `StarGiftOnchainSale.swift` (TON), `BotPaymentForm.swift` (invoices, in Stars too), `GiftCodes.swift`, `AppStore.swift`.
  Paid reactions are in `TelegramEngine.Messages` (`sendStarsReaction`, `cancelPendingSendStarsReaction`,
  `forceSendPendingSendStarsReaction`, `updateStarsReactionPrivacy`, `TelegramEngineMessages.swift:650-676`), paid
  messages in `State/PaidMessages.swift` and `Peers/NoPaidMessagesToken.swift`. The contexts are live lists that also
  change locally after this account's own actions.
- **TDLib 1.8.71:** the balance (`updateOwnedStarCount`), `getStarTransactions`, `getStarSubscriptions`,
  `editStarSubscription`, `editUserStarSubscription`, `reuseStarSubscription`; gifts (`getAvailableGifts`,
  `canSendGift`, `sendGift`, `getReceivedGifts`, `getReceivedGift`, `toggleGiftIsSaved`, `setPinnedGifts`, `sellGift`,
  `deleteGift`, upgrades, crafting, `transferGift`, resale, purchase offers, collections, `setGiftSettings`,
  `toggleChatGiftNotifications`) with auctions (`updateGiftAuctionState`, `updateActiveGiftAuctions`); paid reactions
  (`addPendingPaidMessageReaction`, `commitPendingPaidMessageReactions`, `removePendingPaidMessageReactions`,
  `setPaidMessageReactionType`, `getChatAvailablePaidMessageReactionSenders`, `updateDefaultPaidReactionType`); paid
  messages (`setChatPaidMessageStarCount`, `getPaidMessageRevenue`, `allowUnpaidMessagesFromUser`); subscription links
  (`createChatSubscriptionInviteLink`, `editChatSubscriptionInviteLink`); Premium for Stars (`giftPremiumWithStars`);
  payment forms (`getPaymentForm`, `sendPaymentForm`, no credentials for Stars). It has no updates for received gifts,
  transactions or subscriptions. A TON wallet and on-chain gifts are a large API of their own; buying Stars
  (`getStarPaymentOptions`, `assignStoreTransaction`) needs Telegram's store products.

**The developer's answers (part 5, 2026-12-06):** everything paid with Stars except TON: the balance, transactions and
subscriptions; gifts whole (sending, received, saving, pinning, selling, upgrading, crafting, transferring, resale,
offers, collections, auctions); Premium for Stars; paid reactions and messages; subscription links; paying invoices in
Stars (paid media, bots). Not: the TON wallet and on-chain gifts, buying Stars, revenue and withdrawals. Repositories
after iOS's files in `payments`: `StarsRepository`, `StarGiftRepository`, `StarGiftCollectionRepository`,
`StarGiftAuctionRepository`, `StarGiftOfferRepository`, `PaymentRepository`; paid reactions in `ReactionRepository`,
the price of messages in `ChatSettingsRepository`, subscription links in `InviteLinkRepository`. Received gifts,
transactions and subscriptions live, as iOS's contexts.

**Built (part 5, 2026-12-06):**

- `payments.StarsRepository`: `ownedStarCount()` from `updateOwnedStarCount`; when the store has none it asks one
  transaction of this account, as TDLib's own `StarManager.reload_owned_star_count` (`StarManager.cpp:1783`), since TDLib
  sends the balance at start only when its binlog has it (`:1424-1446`). `starTransactions` and `starSubscriptions` live;
  this account's transactions reload their first page when the balance changes, as iOS's `StarsContext` feeds its
  transactions context; a canceled subscription shows canceled.
- `payments.StarGiftRepository`: `availableGifts()` live (iOS's cached `StarGiftsList`); `receivedGifts(ownerId, filter)`
  live after `ProfileGiftsContext`: selling, deleting and transferring remove a gift, saving keeps or removes it by the
  list's filter, pinning puts the pinned first in their order, upgrading, dropping details and a resale price replace it
  with what `getReceivedGift` gives, a gift sent or bought refreshes its owner's lists, the notifications flag follows
  `toggleChatGiftNotifications`; `giftsForResale` (`ResaleGiftsContext`, a bought gift leaves; the models, symbols and
  backdrops of the first page are kept, `td_api.tl:1975-1977`) and `giftsForCrafting` (`CraftGiftsContext`, crafted
  gifts leave) live; Premium for Stars; the rest TDLib's requests.
- `payments.StarGiftCollectionRepository`: `giftCollections(ownerId)` live; a change to a collection's gifts reloads
  that collection's received list, as iOS's `ProfileGiftsCollectionsContext` updates its gift contexts
  (`StarGiftsCollections.swift:200, 309-338`). `ReceivedGiftLists` keeps the received pages for both.
- `payments.StarGiftAuctionRepository`: `activeGiftAuctions` from `updateActiveGiftAuctions`; `giftAuctionState(auctionId)`
  loads the state, opens the auction in TDLib while viewed (`openGiftAuction`, `closeGiftAuction`) and follows
  `updateGiftAuctionState`.
- `payments.StarGiftOfferRepository`, `payments.PaymentRepository` (an invoice's form, paying it in Stars, the
  receipt): TDLib's requests.
- `ReactionRepository`: paid reactions and `defaultPaidReactionType`; `ChatSettingsRepository`: the price of messages,
  paid message revenue, letting a user write for free; `InviteLinkRepository`: subscription links, kept in the live
  link lists.
- Lists whose TDLib pages carry a next offset are kept as TDLib's own page objects (`ReceivedGifts`,
  `StarTransactions`, …) through `PageLoader`, so their extra fields (the notifications flag, the balance, the resale
  filters) stay with them.
- Not built: the TON wallet, on-chain gifts and withdrawals, buying Stars, revenue.

**The three simplifications made exact (2026-12-06, after the developer asked why):**

- A member in a list with a search query is matched as iOS matches it
  (`ChannelMemberCategoryListContext.replayUpdates`, `PeerNameIndexRepresentation.matchesByTokens`,
  `Postbox/Sources/PeerNameIndexRepresentation.swift:55-125`, `StringIndexTokens.swift`): every word of the query must
  start a word of the name, its Latin spelling, a username or the phone. `StringIndexTokenizer` ports
  `stringIndexTokens` and `postboxTransformedString` over per-platform parts: the ICU transforms CoreFoundation names
  (`kCFStringTransformStripCombiningMarks` = `NFD; [:Mn:] Remove; NFC`, `kCFStringTransformToLatin` = `Any-Latin`,
  swift-corelibs-foundation `CFStringTransform.c:447-449`) through Foundation on iOS, `android.icu` on Android and
  ICU4J 79.1 on the desktop (the developer's choice; 15.3 MB); words through `CFStringTokenizer` on iOS,
  `java.text.BreakIterator` on Android and the desktop, `Intl.Segmenter` on the web. The web has no transliteration
  yet: browsers have none, and the developer asked about ICU4X or ICU compiled to wasm.
- This account's Stars transactions put the new ones on top when the balance changes and keep the loaded rest, as
  iOS's `StarsTransactionsContext` does (`Stars.swift:1253-1287`); TDLib has no update for a new transaction.
- The block list's count is exact: `BlockListsReducer` runs before the peers and the chats replace their values and
  compares a chat's old `blockList` (or a user's old full info, when there's no chat) with the new one, so a sender past
  the loaded pages is counted too. TDLib reports a block only for a chat or a full info it has
  (`MessagesManager.cpp:16362-16410`, `:28716`); only the rest is applied after the request.

**The web's transliteration (2026-12-06, the developer's choice):** ICU4C 79.1 built to wasm with Emscripten, so the
web runs the same `Any-Latin` and `NFD; [:Mn:] Remove; NFC` as ICU4J on the desktop. A separate KMP ICU library was
weighed and dropped as too large for one feature (none exists: KotlinMania's ICU4X ports cover decimals and locales,
ICU4X's own Kotlin bindings are JVM-only, its transliterator is experimental and absent from its JS bindings). The
local npm package `core/telegram/impl/icu` holds the prebuilt `icu-translit.wasm` (713 KB), its loader (54 KB) and the
data with every ICU transform and normalization (`icudt79l.dat`, 1.32 MB; brotli about 0.5 MB for the three), plus ICU's
license; `source/` keeps the wrapper, the data filter and `build.sh` for an ICU upgrade. The module and its data load on
the first use; until then a name keeps no Latin spelling and marks are stripped by `String.normalize`.
