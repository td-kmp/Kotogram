# Stage 13: chat themes and backgrounds

The roadmap's stage 13, after iOS's `TelegramEngine.Themes`.

## 1. Telegram for iOS

- `TelegramEngine.Themes` (`TelegramEngineThemes.swift`, `ChatThemes.swift`): `getChatThemes` (the emoji chat themes),
  `setChatTheme`, `setChatWallpaper`, `setExistingChatWallpaper`, `revertChatWallpaper`, the cloud `themes` and
  `wallpapers`, and `UniqueGiftChatThemesContext`, a live list of the chat themes made from upgraded gifts (`loadMore`,
  `reload`).

## 2. TDLib 1.8.71

- Chat themes: `updateEmojiChatThemes` (the emoji themes), `getGiftChatThemes` (pages with a next offset), `setChatTheme`
  and `updateChatTheme` (stage 10).
- Backgrounds: `getInstalledBackgrounds(for_dark_theme)`, `setDefaultBackground`, `deleteDefaultBackground`,
  `removeInstalledBackground`, `resetInstalledBackgrounds`, `searchBackground`, `getBackgroundUrl`,
  `getDefaultBackgroundCustomEmojiStickers`; `updateDefaultBackground(for_dark_theme)`; a chat's own background is stage
  10's `setChatBackground` with `updateChatBackground`.
- The profile's share theme: `getProfileShareThemeBackdrops`, `setProfileShareTheme`.
- Already built: `StarGiftRepository.getGiftChatThemes` (stage 10 part 5) as a request; iOS keeps those themes as a
  live context here.

## 3. The developer's answers (2026-12-06)

- One `themes.ThemesRepository` after iOS's `Themes`: the emoji chat themes and the default backgrounds as views of
  TDLib's updates, the installed backgrounds as a store view changed after this account's actions, the gift themes as a
  live list (moved from `StarGiftRepository`, as iOS's `UniqueGiftChatThemesContext`).
- As iOS: setting a chat's theme and background (`setChatTheme`, `setChatBackground`, `deleteChatBackground`) moved
  here from stage 10's `PeerInfoRepository`; the share screen's theme went to `PeerInfoRepository`, as iOS keeps it in
  `TelegramEngine.Peers` (`ShareTheme.swift`) and TDLib sends it in `userFullInfo` and `supergroupFullInfo`.

## 4. Built

- `ThemesRepository`:
  - `emojiChatThemes` (`updateEmojiChatThemes`, sent at start when TDLib has them) and `defaultBackgrounds`, light
    and dark (`updateDefaultBackground`, sent at start for both);
  - `installedBackgrounds(forDarkTheme)`: TDLib asks the server each time and puts the default background first, then
    those of the same theme (`BackgroundManager::get_backgrounds_object`). So a removed background leaves the lists
    here, and a new default, a deleted default or a reset asks for the lists again;
  - `giftChatThemes()` with `loadMoreGiftChatThemes()`: the first page afresh when first opened, as iOS's context.
    `setChatTheme` with a gift marks it as that chat's and frees the gift the chat had. That is iOS's
    `withThemePeerId` edit in `_internal_setChatTheme`, applied to TDLib's `usedThemeChatId`;
  - `setChatBackground`, `deleteChatBackground`, `setDefaultBackground`, `deleteDefaultBackground`,
    `removeInstalledBackground`, `resetInstalledBackgrounds`, `searchBackground`, `getBackgroundUrl`.
- `PeerInfoRepository`:
  - `setProfileShareTheme`: TDLib reloads the full info after it, so the store's views see the theme;
  - `getProfileShareThemeBackdrops`: TDLib keeps the backdrops in its database and reloads them itself, as iOS's
    cache.

## 5. Open

- Nothing builds TDLib's emoji lists for photos and backgrounds (`getDefaultChatPhotoCustomEmojiStickers`,
  `getDefaultProfilePhotoCustomEmojiStickers`, `getDefaultBackgroundCustomEmojiStickers`) or a channel's emoji statuses
  (`getDefaultChatEmojiStatuses`, `getThemedChatEmojiStatuses`, `getDisallowedChatEmojiStatuses`). They belong with
  stickers and emoji statuses, not themes.
- `getThemeParametersJsonString` waits for Web Apps (stage 15), and `getTonWalletCardBackgroundGiftCollectionNames` waits
  for TON (stage 21).
