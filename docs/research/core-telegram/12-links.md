# Stage 12: links

The roadmap's stage 12, after iOS's `TelegramEngine.Resolve`.

## 1. Telegram for iOS

- `TelegramEngine.Resolve` has only `getDeepLinkInfo` (`DeepLinkInfo.swift`). The rest of resolving is spread:
  `TelegramEngine.Peers.supportPeerId`, `resolvePeerByName`, `resolvePeerByPhone` (`TelegramEnginePeers.swift:217-242`);
  logging in to a website from a bot's button in `TelegramEngine.Messages` (`requestMessageActionUrlAuth`,
  `acceptMessageActionUrlAuth`, `declineUrlAuth`, `checkUrlAuthMatchCode`, `TelegramEngineMessages.swift:272-284`).
- Parsing `t.me` and `tg://` links into actions is in the UI (TelegramUI's `UrlHandling`), not TelegramCore.

## 2. TDLib 1.8.71

- `getInternalLinkType` parses any Telegram link into one of TDLib's `InternalLinkType`s (what iOS's `UrlHandling`
  does by hand); `getInternalLink` builds one back.
- `getDeepLinkInfo` for an unknown `tg://` link; `getExternalLinkInfo` and `getExternalLink` for a link that may log the
  user in; `getLoginUrlInfo` and `getLoginUrl` for a bot's login button.
- A user by `searchUserByPhoneNumber`, `getUserLink` (this account's link with a token) and `searchUserByToken`;
  `getSupportUser`, `getSupportName`; `getApplicationDownloadLink`; `getCollectibleItemInfo` (a username or a number
  sold on Fragment).
- Pages: `getLinkPreview` (a preview while composing), `getWebPageInstantView`.
- None of it has updates or lists: all requests.
- Already built: `searchPublicChat` and `checkChatUsername` (stage 10), `getMessageLinkInfo` (stage 10),
  `checkChatInviteLink` (stage 10). Folder links, story links and the app's configuration have their stages.

## 3. The developer's answer and what was built (2026-12-06)

- Two repositories: `resolve.ResolveRepository` (iOS's engine name) and `messages.WebPageRepository` (iOS keeps
  webpages in `Messages`); TDLib's request names.
- `ResolveRepository`: `getInternalLinkType`, `getInternalLink`, `getDeepLinkInfo`, `getExternalLinkInfo`,
  `getExternalLink`, `getLoginUrlInfo`, `getLoginUrl`, `searchUserByPhoneNumber`, `getUserLink`, `searchUserByToken`,
  `getSupportUser`, `getSupportName`, `getApplicationDownloadLink`, `getCollectibleItemInfo`.
- `WebPageRepository`: `getLinkPreview`, `getWebPageInstantView`.
