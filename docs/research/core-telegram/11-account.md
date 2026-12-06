# Stage 11: account and privacy

The developer's roadmap (2026-12-06): everything iOS's TelegramCore has. This stage is iOS's `TelegramEngine.AccountData`
and `TelegramEngine.Privacy` without what is already built: the cloud password, the login email and deleting the account
(stage 8's `AuthRepository`), usernames (`AddressNameRepository`, stage 10) and the block list
(`privacy.BlockedPeersRepository`, stage 10). Business settings wait for their own stage.

## 1. Telegram for iOS

- `TelegramEngine.AccountData` (`TelegramEngineAccountData.swift`): `updateAccountPeerName`, `updateAbout`,
  `updateBirthday`, `updatePersonalChannel`, `observeAvailableColorOptions` and `updateNameColorAndEmoji`,
  `updateAccountPhoto`, `updatePeerPhotoExisting`, `removeAccountPhoto`, `updateFallbackPhoto`, `removeFallbackPhoto`,
  `setEmojiStatus` and `setStarGiftStatus`, `requestChangeAccountPhoneNumberVerification`,
  `requestNextChangeAccountPhoneNumberVerification`, `requestChangeAccountPhoneNumber`, `acceptTermsOfService`,
  `updateAdMessagesEnabled`; the business functions and the notification token (stage 9) aside.
- `TelegramEngine.Privacy` (`TelegramEnginePrivacy.swift`): `requestAccountPrivacySettings`,
  `updateSelectiveAccountPrivacySettings`, `updateGlobalPrivacySettings`, `updateAccountAutoArchiveChats`,
  `updateNonContactChatsPrivacy`, `updateAccountKeepArchivedFolders`, `updateAccountKeepArchivedUnmuted`,
  `updateAccountRemovalTimeout`, `updateGlobalMessageRemovalTimeout`, `updatePhoneNumberDiscovery`,
  `updateCloseFriends`, `activeSessions`, `webSessions`, `terminateAnotherSession`, `confirmNewSessionReview`,
  `cleanupSessionReviews`.
- Live: `ActiveSessionsContext` loads the sessions when made and reloads on every authorization list update
  (`ActiveSessionsContext.swift:29-41`); it removes a terminated session and changes a toggled one in place (`:86-158`).
  `WebSessionsContext` is the same for websites (`RecentWebSessions.swift`).
- Not live: the privacy settings are one request per screen, `requestAccountPrivacySettings`
  (`UpdatedAccountPrivacySettings.swift:57-75`): every privacy key, the account's lifetime, the global settings and the
  default auto-delete timer at once; the screen keeps them and changes them after its own edits.

## 2. TDLib 1.8.71

- Profile: `setName`, `setBio`, `setBirthdate`, `setPersonalChat`, `setProfilePhoto` (with `is_public` for the fallback
  photo), `deleteProfilePhoto`, `getUserProfilePhotos` (pages by offset with a total), `setEmojiStatus`,
  `getDefaultEmojiStatuses`, `getRecentEmojiStatuses`, `clearRecentEmojiStatuses`, `getThemedEmojiStatuses`,
  `setAccentColor`, `setProfileAccentColor`, `setMainProfileTab`, `toggleHasSponsoredMessagesEnabled`.
- Phone number change: `sendPhoneNumberCode` with `phoneNumberCodeTypeChange`, `resendPhoneNumberCode`,
  `checkPhoneNumberCode`, `reportPhoneNumberCodeMissing`, `sendPhoneNumberFirebaseSms`.
- Terms of service: `updateTermsOfService` and `acceptTermsOfService`.
- Privacy: `getUserPrivacySettingRules` and `setUserPrivacySettingRules` per `UserPrivacySetting` (the phone number's
  discovery is one of them), `updateUserPrivacySettingRules`; `getReadDatePrivacySettings`, `getNewChatPrivacySettings`,
  `getArchiveChatListSettings` with their setters; `getAccountTtl` and `setAccountTtl`;
  `getDefaultMessageAutoDeleteTime` and `setDefaultMessageAutoDeleteTime`; `getCloseFriends` and `setCloseFriends`.
- Sessions: `getActiveSessions`, `terminateSession`, `terminateAllOtherSessions`, `confirmSession`,
  `toggleSessionCanAcceptCalls`, `toggleSessionCanAcceptSecretChats`, `setInactiveSessionTtl`, `updateUnconfirmedSession`;
  websites: `getConnectedWebsites`, `disconnectWebsite`, `disconnectAllWebsites`.
- Palettes: `updateAccentColors`, `updateProfileAccentColors`.
- Updates exist only for the privacy rules, the palettes, the terms of service and an unconfirmed session. The sessions,
  the websites, the lifetime, the global settings, the default timer and close friends have none.

## 3. Telegram Desktop

The same lines in `SourceFiles/api`: `api_user_privacy`, `api_authorizations` (a list with a reload), `api_websites`,
`api_self_destruct` (the lifetime and the default timer), `api_global_privacy`, `api_peer_photo`, `api_peer_colors`.

## 4. The developer's answers (2026-12-06)

- Four repositories after iOS: `AccountDataRepository`, `PrivacyRepository`, `ActiveSessionsRepository`,
  `WebSessionsRepository` (the last two as iOS's contexts); TDLib's request names.
- The settings TDLib sends no updates for are views in the store: loaded when first opened, changed after this
  account's own edits, so every screen sees one value.

## 5. Built

- `account.AccountDataRepository`: the profile's requests (name, bio, birthdate, personal channel, photos, emoji status,
  colours, the profile's main tab, sponsored messages for Premium), the phone number change (`sendPhoneNumberCode` with
  its type, resending, checking, a missing code, Firebase), the terms of service; views: `accentColors` and
  `profileAccentColors` (TDLib's palettes), `termsOfService` (cleared when accepted), `userProfilePhotos` (a live
  `PagedList`: a new photo reloads this account's first page, a deleted one leaves), `defaultEmojiStatuses`,
  `themedEmojiStatuses` and `recentEmojiStatuses` (a set status goes on top, clearing empties it).
- `privacy.PrivacyRepository`: the rules per setting (TDLib's updates, the first load and this account's changes), read
  date, new chat and archive settings, the account's lifetime, the default auto-delete timer and close friends as views.
- `privacy.ActiveSessionsRepository`: the sessions, reloaded on every `updateUnconfirmedSession` as iOS reloads on
  authorization updates; terminating, confirming, the toggles and the inactive lifetime edit the list in place;
  `unconfirmedSessions` (the latest and their count).
- `privacy.WebSessionsRepository`: the connected websites; disconnecting edits the list.
- `AccountStore.refreshedView`: a view loaded on each opening and read from the store, shared by the new repositories.
