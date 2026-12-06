# Stage 14: stories

The roadmap's stage 14, after iOS's stories in `TelegramEngine.Messages`.

## 1. Telegram for iOS

- Engine functions (`TelegramEngineMessages.swift`, `Stories.swift`): `getStory`, `uploadStory` and the upload queue
  (`PendingStoryManager`: `pendingStoryUploads`, `storyUploadProgress`, `allStoriesUploadEvents`, `cancelStoryUpload`),
  `editStory`, `editStoryPrivacy`, `deleteStories`, `updateStoriesArePinned` (kept on the profile),
  `updatePinnedToTopStories`, `markStoryAsSeen`, `setStoryReaction`, `sendStoryStars`, `enableStoryStealthMode`,
  `checkStoriesUploadAvailability`, `exportStoryLink`, `refreshStories`, `refreshStoryViews`; the live ones
  `beginStoryLivestream` and `pollAndGetLiveStory`.
- Contexts (`StoryListContext.swift`, `EngineStoryViewListContext.swift`):
  - `StorySubscriptionsContext`: the peers with active stories, main and hidden, with `loadMore`;
  - `PeerExpiringStoryListContext`: one peer's active stories;
  - `PeerStoryListContext`: a peer's profile stories, archive or album (`folderId`), with `pinnedIds`, `totalCount` and
    the albums (`availableFolders`). It follows `stateManager.storyUpdates`: an added or changed story is inserted,
    replaced or removed by whether it still belongs (the archive takes every story, the profile the pinned ones, an
    album those with its id); a deleted one leaves with the count and the pinned ids; it also takes views, the user's
    reaction, the pinned order and album membership. Albums are created, renamed, reordered and deleted here;
  - `SearchStoryListContext`: stories by hashtag, cashtag, location or venue;
  - `EngineStoryViewListContext`: a story's viewers, reactions and reposts, with the counts;
  - `BotPreviewStoryListContext`: a bot's preview media.
- Story statistics and public forwards are in `Statistics` (`StoryStatistics.swift`).

## 2. TDLib 1.8.71

- A story: `getStory`, `openStory` and `closeStory` (viewing), `setStoryReaction`, `reportStory`,
  `getStoryAvailableReactions`, `activateStoryStealthMode` with `updateStoryStealthMode`.
- Posting and editing: `canPostStory`, `getChatsToPostStories`, `postStory` (returns a temporary story, then
  `updateStoryPostSucceeded` with the old id or `updateStoryPostFailed`), `editStory`, `editStoryCover`,
  `editStoryMusic`, `setStoryPrivacySettings`, `toggleStoryIsPostedToChatPage`, `deleteStory`. TDLib uploads the files
  and puts the stories being posted into the poster's `chatActiveStories` (`StoryManager::get_chat_active_stories_object`).
- Active stories: `loadActiveStories(story_list)` (404 at the end; the stories come as `updateChatActiveStories`,
  sorted by `order` and chat id), `updateStoryListChatCount`, `setChatActiveStoriesList`, `getChatActiveStories`.
- A chat's lists: `getChatPostedToChatPageStories` (pinned first when `from_story_id` is 0, then by decreasing id),
  `getChatArchivedStories` (needs `can_edit_stories`), `getStoryAlbumStories`, `setChatPinnedStories`; albums
  `getChatStoryAlbums`, `createStoryAlbum`, `setStoryAlbumName`, `reorderStoryAlbums`, `deleteStoryAlbum`,
  `addStoryAlbumStories`, `removeStoryAlbumStories`, `reorderStoryAlbumStories`.
- Interactions: `getStoryInteractions` (own stories) and `getChatStoryInteractions` (a chat's, for administrators),
  pages with a next offset.
- Search: `searchPublicStoriesByTag`, `searchPublicStoriesByLocation`, `searchPublicStoriesByVenue`.
- Updates: `updateStory` and `updateStoryDeleted` come only for stories TDLib has already given the app
  (`Story::is_update_sent_`, `StoryManager::on_story_changed`).
- Elsewhere: live stories (`startLiveStory`, `joinLiveStory`, the RTMP URL, the streamer, paid reactions, top donors and
  `updateLiveStoryTopDonors`) are group calls; `getStoryStatistics` and `getStoryPublicForwards` are statistics;
  `editBusinessStory` and `deleteBusinessStory` are business; `getStoryNotificationSettingsExceptions` is the stories'
  twin of the chat exceptions in `NotificationSettingsRepository`.

## 3. Telegram Desktop and Telegram X

- Desktop's `Data::Stories` (`data_stories.h`): the sources of the main and hidden lists, each peer's stories, the
  archive and the saved (profile) lists, albums, the viewers' slices, the stealth mode, reactions.
- Telegram X (`Tdlib.java`): the active stories by chat and by list with the lists' counts, moving a chat between
  lists on `updateChatActiveStories`; the other story updates go to listeners. It doesn't post stories.

## 4. Kotogram today

- `AccountState.activeStories` follows `updateChatActiveStories` (an empty one is dropped), and the chat list's rows
  carry them (`ChatListEntry.stories`). `ChatListRepository.loadStories` loads every page of both lists at once.

## 5. The developer's answers (2026-12-06)

- Three repositories after iOS, in `messages` as iOS keeps stories in `TelegramEngine.Messages`: `StoryRepository`,
  `StoryListRepository` (with the active stories' loading moved from `ChatListRepository`) and
  `StoryInteractionRepository`.
- Each in its own stage: live stories with calls (stage 17), statistics and public forwards with boosts and statistics,
  business stories with business, bots' previews with bots (stage 15). The story notification exceptions go next to the
  chats' in `NotificationSettingsRepository`.

## 6. Built

- `StoryRepository`:
  - `story(storyPosterChatId, storyId)`: the store keeps every story of `updateStory` and asks `getStory` once for
    one it lacks (TDLib answers that without an update);
  - posting after iOS's `PendingStoryManager`: TDLib sends a story being posted as `updateStory` before its upload,
    so `storyUploadProgress` follows its file, and `storyPostResults` gives `updateStoryPostSucceeded` and
    `updateStoryPostFailed`;
  - `stealthMode` (`updateStoryStealthMode`); posting, editing, the cover and the music, privacy, the chat page,
    deleting (which also cancels posting), opening and closing, reactions, reports, the stealth mode.
- `StoryListRepository`:
  - `activeStories(storyList)`: the chats of `updateChatActiveStories` in TDLib's order with
    `updateStoryListChatCount`, `loadMoreActiveStories` until TDLib's 404;
  - `chatActiveStories(chatId)`: asked once with `getChatActiveStories`;
  - `chatPostedToChatPageStories`, `chatArchivedStories` and `storyAlbumStories`: live lists as iOS's
    `PeerStoryListContext`. `StoryListsReducer` replays `updateStory`, `updateStoryPostSucceeded` and
    `updateStoryDeleted`: a story joins, stays in or leaves a list by whether it still belongs (the page takes the
    stories posted to it, pinned first, then the newest; the archive takes all; an album takes those with its id, at
    the beginning as TDLib adds them). A story older than the last loaded one waits for its page, as the next page
    starts at the last loaded story. Pinning re-sorts the page;
  - `chatStoryAlbums`: a store view; creating, renaming, reordering and deleting edit it. Adding stories reloads the
    album's list, and reordering moves the stories to the beginning as TDLib does;
  - searches by tag, location and venue are requests.
- `StoryInteractionRepository`: viewers, reactions and reposts of this account's stories and a chat's, TDLib's pages
  kept whole and deduplicated as iOS's `uniqueId`. A sender this account blocks shows the new block list in the lists at
  once, as iOS keeps `isBlockedFromStories` on peers.
- `ChatListRepository.loadStories` went; the chat list loads both active lists through `loadMoreActiveStories`.
- `NotificationSettingsRepository.getStoryNotificationSettingsExceptions`.
