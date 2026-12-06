# Stage 18: notices and Premium

The roadmap's stage 18: suggestions from the server, Premium, the app's configuration (iOS's `Notices`).

## 1. Telegram for iOS

- `TelegramEngine.Notices`: the server's suggestions (`getServerProvidedSuggestions`, `dismissServerProvidedSuggestion`,
  the peer-specific ones, the dismissed ones).
- Premium in `TelegramEngine.Payments`: the promo configuration, the limits from the app's configuration, gift codes
  and giveaways (`GiftCodes.swift`), purchases through the App Store.
- The app's configuration (`AppConfiguration`) is kept live in Postbox's preferences.

## 2. TDLib 1.8.71

- Suggestions: `updateSuggestedActions` (sent at the start, then added and removed ones), `hideSuggestedAction`.
- The account: `updateFreezeState` (a frozen account, its dates and appeal link), `updateAgeVerificationParameters`,
  `updateSpeedLimitNotification` (a download or upload slowed down, an offer of Premium).
- `getApplicationConfig`: the server's configuration as JSON; TDLib sends no update for it.
- Premium: `getPremiumState`, `getPremiumFeatures`, `getPremiumLimit`, `getPremiumStickerExamples`,
  `getPremiumInfoSticker`, `viewPremiumFeature`, `clickPremiumSubscriptionButton`; gift codes and giveaways
  (`checkPremiumGiftCode`, `applyPremiumGiftCode`, `launchPrepaidGiveaway`, `getGiveawayInfo`,
  `getPremiumGiveawayPaymentOptions`, `getStarGiveawayPaymentOptions`); store purchases (`canPurchaseFromStore`,
  `assignStoreTransaction`).
- Already built: `giftPremiumWithStars` and `getPremiumGiftPaymentOptions` in `StarGiftRepository` (stage 10).

## 3. The developer's answers (2026-12-06)

- `notices.NoticesRepository`, as `TelegramEngine.Notices`, and `payments.PremiumRepository`.
- Store purchases: TDLib's two requests now; Google Play Billing and StoreKit in the shell later, with buying Stars.

## 4. Built

- `NoticesRepository`: `suggestedActions` (`updateSuggestedActions` added and removed), `freezeState`
  (`updateFreezeState`), `ageVerificationParameters`, `applicationConfig` (a store view asked on each opening, as
  TDLib sends no update for it), `hideSuggestedAction` (TDLib reports the removal).
- `PremiumRepository`: `premiumState` (a store view, as iOS keeps its Premium promo), features, limits, sticker
  examples and the info sticker, `viewPremiumFeature`, `clickPremiumSubscriptionButton`, gift codes and giveaways,
  the store purchase requests, and `speedLimitNotifications` (`updateSpeedLimitNotification`) as events.
