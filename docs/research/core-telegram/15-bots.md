# Stage 15: bots and Web Apps

The roadmap's stage 15, after iOS's bot files in TelegramCore.

## 1. Telegram for iOS

- `Messages/BotWebView.swift`: Web Apps (`requestWebView`, `requestSimpleWebView`, `requestAppWebView`,
  `requestMainWebView`, `requestChatJoinWebView`, `sendWebViewData`, `invokeBotCustomMethod`), whether a bot may write
  (`canBotSendMessages`, `allowBotSendMessages`), a Mini App's storage in Postbox preferences (`setBotStorageValue`,
  `clearBotStorage`, `secureBotStorageUuid`, `updateBotBiometricsState`, `botsWithBiometricState`), affiliate programs
  (`EngineSuggestedStarRefBotsContext`, `EngineConnectedStarRefBotsContext`, `connectStarRefBot`,
  `removeConnectedStarRefBot`, `getStarRefBotConnection`, `updateStarRefProgram`), business bots.
- `Messages/AttachMenuBots.swift`: the attachment menu's bots, cached and kept in sync
  (`managedSynchronizeAttachMenuBots`), `addBotToAttachMenu`, `removeBotFromAttachMenu`, `getAttachMenuBot`,
  `getBotApp`.
- `Messages/PreparedInlineMessages.swift` (`getPreparedInlineMessage`, `checkBotDownload`),
  `Messages/RequestStartBot.swift`, `Messages/InviteUsersToBot.swift`, `Messages/ForwardGame.swift`.
- `Peers/UpdateBotInfo.swift` (name, about, description, emoji status access, custom verification),
  `Peers/BotUsernames.swift`, `Peers/BotRecomendation.swift` (similar bots, cached), `Peers/BotProfileWidget.swift`;
  a bot's preview media as `BotPreviewStoryListContext`.

## 2. TDLib 1.8.71, what a user can call

- Web Apps: `getWebAppUrl`, `openWebApp` and `closeWebApp` (`updateWebAppMessageSent` asks to close one),
  `getWebAppLinkUrl`, `getMainWebApp`, `searchWebApp`, `getWebAppPlaceholder`, `sendWebAppData`,
  `sendWebAppCustomRequest`, `checkWebAppFileDownload`, `getThemeParametersJsonString`, `getPreparedInlineMessage`,
  `getPreparedKeyboardButton`, `toggleBotCanManageEmojiStatus`, `canBotSendMessages`, `allowBotToSendMessages`,
  `getGrossingWebAppBots`, `getGuardBotWebAppUrl` (after `chatJoinResultGuardBotApprovalRequired`);
  `updateTrustedMiniAppBots`.
- The attachment menu: `updateAttachmentMenuBots`, `getAttachmentMenuBot`, `toggleBotIsAddedToAttachmentMenu`.
- Bots in chats: `sendBotStartMessage`, `shareUsersWithBot`, `shareChatWithBot`, `getRecentInlineBots`,
  `getBotSimilarBots`, `getBotSimilarBotCount`, `openBotSimilarBot`.
- Own bots: `getOwnedBots`, `createBot`, `checkBotUsername`, the name, descriptions, photo and settings, the usernames
  and the Premium suffixes (`updateAllowedBotUsernamePremiumSuffixes`), `inviteUsersToBot`, verification, media
  previews (`getBotMediaPreviews`, `getBotMediaPreviewInfo`, add, edit, reorder, delete).
- Affiliate programs: `searchAffiliatePrograms`, `connectAffiliateProgram`, `disconnectAffiliateProgram`,
  `getConnectedAffiliateProgram`, `getConnectedAffiliatePrograms`, `searchChatAffiliateProgram`,
  `setChatAffiliateProgram`.
- Nothing for a Mini App's storage or biometrics: TDLib keeps none.
- Elsewhere: business bots (business), `checkWalletBotBalance` (TON), the bot-only requests.

## 3. Kotogram today

- `InlineBotRepository` (`getInlineQueryResults`, `getCallbackQueryAnswer`), `MessagesRepository`
  (`sendInlineQueryResultMessage`), `ResolveRepository` (a bot's login button), `ChatSearchRepository` (similar
  chats as a store view), `ChatMemberRepository.joinChat` (returns TDLib's `ChatJoinResult`).

## 4. A Mini App's storage on the platforms

- Telegram's Mini Apps keep three things on the device only:
  - DeviceStorage: strings by key for each bot, up to 5 MB a bot (`maxBotStorageSize` on iOS, the same check on
    Android). iOS keeps them in Postbox preferences, Android in a plain JSON file per account and bot
    (`BotStorage.java`, `files/apps_storage/`);
  - SecureStorage: up to 10 keys a bot. iOS puts each value in the Keychain (`WebAppSecureStorage.swift`, service
    `TMASecureStorage`) and TelegramCore keeps a random uuid per account; Android keeps a JSON file per storage id
    and bot, encrypted with AES-GCM by a key in the AndroidKeyStore, and `secure_config.json` names the account of each
    storage id. Restoring offers the values of accounts no longer signed in on the device;
  - biometry: per bot a device id, whether access was asked and granted, and a token encrypted by a key that only
    a fingerprint or a face opens (BiometricPrompt, LAContext).
- TDLib keeps none of it. DataStore has no encryption of its own: the official `datastore-tink` (`AeadSerializer`,
  DataStore 1.3.0) is Tink for Java.

## 5. The developer's answers (2026-12-06)

- Repositories by iOS's files: `WebAppRepository`, `InlineBotRepository` extended, `BotInfoRepository`, similar bots
  in `ChatSearchRepository`, `AffiliateProgramRepository` in payments.
- The Mini App storage is built now, first, in `core:telegram`, the data in DataStore, the key where each platform
  keeps secrets:
  - Android: an AES key inside the AndroidKeyStore, as Telegram Android's `BotStorage`;
  - iOS: an EC key in the Keychain with `SecKeyCreateEncryptedData` (ECIES with AES-GCM), as CommonCrypto has no
    public AES-GCM and CryptoKit is Swift only;
  - desktop: the Keychain on macOS, the Credential Manager on Windows, the Secret Service on Linux (libsecret loaded
    at runtime; without it SecureStorage is unsupported, as on Android without a keystore), through NNA in
    `core:platform:*`, the JDK's AES-GCM encrypting;
  - web: a non-extractable WebCrypto key in IndexedDB.
- SecureStorage is one encrypted DataStore of the app, by storage id with the owner of each, so it outlives a
  sign-out as on Android; DeviceStorage and the biometry state are DataStores of the account, a file per bot, not
  encrypted, as on iOS and Android. Tests use a fake cipher and never touch the Mac's Keychain.

## 6. Built: part 1, a Mini App's storage

- `messages.BotStorageRepository` (iOS's names from `BotWebView.swift` and `WebAppSecureStorage`):
  - DeviceStorage: `getBotStorageValue`, `setBotStorageValue`, `clearBotStorage`, a DataStore of preferences per bot in
    the account's directory, 5 MB of values a bot (`QuotaExceeded` past it);
  - SecureStorage: `getSecureStorageValue` (with `canRestore`), `setSecureStorageValue` (10 keys a bot),
    `clearSecureStorage`, `checkSecureStorageRestoreAvailability` and `transferSecureStorageValues`. One encrypted
    DataStore of the app holds a storage per Telegram user, as Android's `secure_config.json` names its owner; the
    storages of users no longer signed in here (`AccountRepository.activeAccounts`) can be restored, a bot's values
    moving into this user's storage as iOS's `transferAllValues` does. `Unsupported` when the platform has no secret
    store;
  - biometry: `botBiometricsState`, `updateBotBiometricsState` (a device id made once), `botsWithBiometricState`, a
    DataStore of the account.
- `EncryptedSerializer` encrypts the wrapped serializer's bytes whole, as `datastore-tink`'s `AeadSerializer`; a
  storage that can't be decrypted starts empty (`ReplaceFileCorruptionHandler`), as Android's `BotStorage` does.
- `StorageCipher` per platform: `KeystoreStorageCipher` (Android), `KeychainStorageCipher` (iOS), `DesktopStorageCipher`
  with `MacKeychain`, `WindowsCredentials` (`wincred.h` through cinterop) and `LinuxSecretService` (libsecret through
  `dlopen`, C glue in `secret.def`) in `core:platform:*` over NNA, `WebCryptoStorageCipher` (web).
- On the web the storages are files of the Origin Private File System (DataStore 1.3.0's `WebOpfsStorage`), as
  `localStorage` holds a few MB for the whole origin, less than one bot may keep. `WebOpfsStorage` keeps a file in the
  OPFS root, whose names can't hold a slash, so the web's names are flat (`kotogram-accounts-account-1-…`);
  `WorkerAccountDirectories` lists and deletes an account's files there, so `UnusedAccountDirectories` clears a removed
  account's. Not yet run in a browser.

## 7. Built: part 2, Web Apps

- `messages.WebAppRepository`: `attachmentMenuBots` (`updateAttachmentMenuBots`) and `trustedMiniAppBotIds`
  (`updateTrustedMiniAppBots`) as views, `webAppMessagesSent` (`updateWebAppMessageSent`: the Web App to close),
  `grossingWebAppBots` as a live list with `loadMoreGrossingWebAppBots`; opening and closing Web Apps, their URLs
  (side menu and buttons, links, the main Web App, a guard bot's after `chatJoinResultGuardBotApprovalRequired`),
  search, the placeholder, data and custom requests, file downloads, the theme's JSON, prepared messages and
  buttons, the emoji status permission, whether a bot may write (`canBotSendMessages` gives false for TDLib's 404),
  the attachment menu.

## 8. Built: part 3, bots

- `peers.BotInfoRepository` (iOS's `UpdateBotInfo.swift`, `BotUsernames.swift`, `InviteUsersToBot.swift`,
  `BotPreviewStoryListContext`): this user's bots as a store view (a created bot asks for the list again), creating a
  managed bot, usernames and their Premium suffixes (`updateAllowedBotUsernamePremiumSuffixes`), name, descriptions,
  photo, settings, inviting users, verification; a bot's media previews and those of a language as store views.
  TDLib names a preview by any file of its media (`get_fake_input_media`), so adding, editing, reordering and deleting
  edit them in place.
- `InlineBotRepository`: the recent inline bots as a store view, `sendBotStartMessage`, `shareUsersWithBot` and
  `shareChatWithBot`.
- `ChatSearchRepository`: a bot's similar bots as a store view, as similar chats are, with their count and
  `openBotSimilarBot`.

## 9. Built: part 4, affiliate programs

- `payments.AffiliateProgramRepository` (iOS's `EngineSuggestedStarRefBotsContext` and
  `EngineConnectedStarRefBotsContext`): the programs found for an affiliate and order, and the connected ones, as
  live lists of TDLib's pages. Connecting puts a program at the beginning of the connected list, disconnecting takes
  it out, as iOS's `remove(url)`; a program of a chat (`searchChatAffiliateProgram`), a bot's own program
  (`setChatAffiliateProgram`).
