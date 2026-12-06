# Stage 17: calls

The roadmap's stage 17, after iOS's `TelegramEngine.Calls`, with the live stories stage 14 left for it.

## 1. Telegram for iOS

- `State/CallSessionManager.swift`: a one-to-one call's state machine (requesting, ringing, accepting, active,
  terminated) and its signaling data; the media is `TelegramVoip` (tgcalls with WebRTC), outside TelegramCore.
- `TelegramEngine/Calls/TelegramEngineCalls.swift`, `GroupCalls.swift`, `RateCall.swift`: group calls and video
  chats (join, leave, mute, raise a hand, volume, recording, screen sharing, invites, streams), a live list of a
  group call's participants (`GroupCallParticipantsContext`), rating a call and its debug log;
  `State/ConferenceCallE2EContext.swift` for encrypted conference calls.
- `TelegramEngine/Messages/CallList.swift`: the call history, a live view of the messages with calls.
- Live stories (`beginStoryLivestream`, `pollAndGetLiveStory`) run on group calls.

## 2. TDLib 1.8.71

- One-to-one calls: `createCall`, `acceptCall`, `discardCall`, `sendCallSignalingData`, `sendCallRating`,
  `sendCallDebugInformation`, `sendCallLog`; `updateCall` (the call's state: pending, exchanging keys, ready with the
  servers and keys for the media, hanging up, discarded, error) and `updateNewCallSignalingData`.
- Group calls and video chats: `createVideoChat`, `createGroupCall`, `getGroupCall`, `joinVideoChat`, `joinGroupCall`,
  `leaveGroupCall`, `endGroupCall`, scheduling, titles, muting new participants, messages and paid reactions,
  recording, screen sharing, invites and links, RTMP, a participant's mute, volume, hand and speaking, streams and
  their segments, `encryptGroupCallData` and `decryptGroupCallData`; `updateGroupCall`, `updateGroupCallParticipant`,
  `updateGroupCallParticipants`, `updateGroupCallVerificationState`, the group call messages' updates,
  `loadGroupCallParticipants` (participants come as updates).
- Live stories: `startLiveStory`, `joinLiveStory`, the RTMP URL, the streamer, the senders, paid reactions, top donors
  and `updateLiveStoryTopDonors`.
- The call history: `searchCallMessages`, `deleteAllCallMessages`.
- TDLib gives the signaling and the state only: the audio and the video need tgcalls (or WebRTC on the web), as
  Telegram X and Telegram for Android ship it.

## 3. Kotogram today

- Nothing of calls yet, not even the call history.

## 4. The developer's answers (2026-12-06)

- Only TDLib's side in this stage: the media engine (tgcalls, WebRTC on the web) becomes a module of its own later,
  as iOS's `TelegramVoip` is outside TelegramCore, after a research of its build on every platform.
- Package `calls`, as `TelegramEngine.Calls`: `CallRepository`, `GroupCallRepository` (with live stories) and
  `CallListRepository`.

## 5. Built: part 1, calls and their history

- `CallRepository`: every call of `updateCall` in the store, `activeCalls` (those not discarded or failed) and
  `call(callId)`; `callSignalingData` (`updateNewCallSignalingData`) for the media engine to come; creating,
  accepting, discarding, the signaling data, rating, debug information and logs. TDLib keeps the state machine that
  iOS's `CallSessionManager` keeps itself.
- `CallListRepository`: the call history, all or missed, as live pages of `searchCallMessages`. `CallsReducer` puts
  a new call message at the beginning, replaces a changed one (a conference call ends) and takes a deleted one out;
  calls and conference calls count, and a missed one is incoming and missed or declined, as TDLib's
  `get_message_content_index_mask` decides. `deleteAllCallMessages` empties the lists.
- A flaky test of the message history (the history opened before the store had the chat) now waits for the chat.

## 6. Built: part 2, group calls, video chats and live stories

- `GroupCallRepository`: `groupCall` (asked once, then `updateGroupCall`), `groupCallParticipants` in TDLib's order
  (an empty `order` takes a participant out, as TDLib says) with `loadMoreGroupCallParticipants` (the participants
  come as updates, as iOS's `GroupCallParticipantsContext` loads them), `groupCallParticipantUserIds`
  (`updateGroupCallParticipants`), `groupCallVerificationState`, `groupCallMessages` (new, deleted and failed ones),
  `groupCallMessageLevels`, `liveStoryTopDonors` (asked once, then `updateLiveStoryTopDonors`), and
  `groupCallPaidReactions` as events. Every action on a call, a participant or a message is a request whose result
  TDLib reports in these updates; video chats, group calls, conference encryption, streams, recording, screen
  sharing, invites and live stories (`startLiveStory`, `joinLiveStory`, the streamer, the senders, paid reactions).
