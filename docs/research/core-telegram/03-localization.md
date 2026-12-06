# Stage 3 of `core:telegram`: localization

Read on 2026-12-05:

- Telegram for iOS `4334a02` (2026-11-30);
- Telegram for macOS `048f6f1` (2026-12-05);
- Telegram Desktop `df09f14` (2026-12-05);
- Telegram X `e220807` (2026-12-03);
- TDLib 1.8.71 `fb93d53`.

Line numbers are those commits'. Kotogram's `feature:language` and the countries in `feature:auth` were looked at only to
compare.

What the user sees was decided in November and stays ([localization.md](../../design/localization.md)):

- the `macos` pack;
- English bundled;
- "Continue in …" at sign-in;
- the system's per-app language followed;
- the splash, with English after 3 s.

This stage moves that into `core:telegram` after iOS's structure, together with the countries.

## 1. Telegram for iOS (TelegramCore, TelegramPresentationData, TelegramUI)

- **One language for the app.** `LocalizationSettings(primaryComponent, secondaryComponent)`
  (`SyncCore_LocalizationSettings.swift:4, 52-56`) lives in the account manager's shared data, beside the proxy
  settings.
  - A component holds the language code, the native name, every string and the plural code.
  - The secondary component is the base pack.
- **UI strings** come from it through TelegramPresentationData: `PresentationStrings(primaryComponent:
  secondaryComponent:)`, or the bundled English when there is none (`PresentationData.swift:436-439`).
  - They are read synchronously at start (`currentPresentationDataAndSettings`, `:249`).
  - Every change is followed after that (`updatedPresentationData`, `:758`).
- **The connection's language.** Every account's network starts with `langPack`, the app's category, and `langPackCode`,
  the stored primary code or `en` (`Network.swift:578-581`).
- **`TelegramEngine.Localization`** (`TelegramEngineLocalization.swift:4-40`) is a part of every account's engine:
  - `getCountriesList`;
  - `markSuggestedLocalizationAsSeenInteractively`;
  - `synchronizedLocalizationListState`, `requestLocalizationPreview`, `removeSavedLocalization`: the settings' list;
  - `suggestedLocalizationInfo`;
  - `downloadAndApplyLocalization`.
- **`TelegramEngineUnauthorized.Localization`** (`:45-69`) is the sign-in's part: `getCountriesList`,
  `markSuggestedLocalizationAsSeenInteractively`, `currentlySuggestedLocalization`, `downloadAndApplyLocalization`.
- **A switch** (`downloadAndApplyLocalization`, `Localizations.swift:111-170`) runs in this order:
  1. the pack's info;
  2. the pack and its base;
  3. `LocalizationSettings` and the list of saved packs;
  4. the new code for the account's connection (`updateApiEnvironment`, `:152`);
  5. `help.test`, which makes the connection use it.
- **Updates.** `managedLocalizationUpdatesOperations` asks `langpack.getDifference` for both components and writes the
  result back into `LocalizationSettings` (`ManagedLocalizationUpdatesOperations.swift:70, 165-230`).
- **The suggestion before sign-in.**
  - `currentlySuggestedLocalization(extractKeys:)` reads `help.getConfig`'s `suggested_lang_code`, then the languages
    and the asked keys in that language (`Localizations.swift:6-40`).
  - The splash asks for `Login.ContinueWithLocalization` (`AuthorizationSequenceSplashController.swift:40`).
  - A tap marks the suggestion as seen (`:239`).
- **The suggestion after sign-in.**
  - When the config's code changes, it is written into the account's preferences as
    `SuggestedLocalizationEntry(languageCode, isSeen: false)` (`ManagedConfigurationUpdates.swift:51-58`).
  - The chat list offers it in a dialog when it is not seen, not `en` and not the language in use
    (`ChatListController.swift:2419-2460`). The dialog takes its own keys from that pack
    (`LanguageSuggestionController.swift`).
  - Either answer marks it as seen.
- **Countries.**
  - `getCountriesList(accountManager:langCode:)` sends `help.getCountriesList` with the stored list's hash.
  - It keeps the answer in the account manager's shared data, and the stored list shows at once (`Countries.swift:103-140`).
  - The country picker passes `langCode: nil`, so the connection's language decides
    (`AuthorizationSequenceCountrySelectionController.swift:81, 106`).

## 2. Telegram for macOS

- It uses the same TelegramCore, so the same `LocalizationSettings`.
- **After sign-in** (`ApplicationContext.swift:1025-1040`) it checks `SuggestedLocalizationEntry`. If there is none, or
  it is not seen and is neither `en` nor the language in use:
  1. it takes the system's first preferred language;
  2. unless that is `en`, it asks `suggestedLocalizationInfo` for it, with `Suggest.Localization.Header` and
     `Suggest.Localization.Other`;
  3. it opens a dialog when two or more languages come back.
- **Countries** are fetched when each account starts (`AccountContext.swift:961`).
- The sign-in's "Continue in …" is in [localization.md](../../design/localization.md) (macOS's `AuthController`).

## 3. Telegram Desktop

- `Lang::CloudManager` (`lang_cloud_manager.cpp`) holds one language for the app.
- **The server's suggestion** comes with the config (`setSuggestedLanguage`, `:253-271`). The intro offers it with one
  string in that language, `lng_switch_to_this` (`intro_widget.cpp:140, 282-304`).
- **A switch** changes the pack's id and re-inits the MTProto connection, so the server sees the new code
  (`switchLangPackId`, `changeIdAndReInitConnection`, `:602-621`).
- **After sign-in** there is no offer, except an old one for users of a legacy pack (`offerSwitchLangPack`, `:330-381`).

## 4. Telegram X

- **Every client gets the options**: `language_pack_database_path` and `localization_target` at start, `language_pack_id`
  always (`Tdlib.java:5992-5999`). The chosen pack is kept in the app's settings, one for every account.
- **A switch** (`applyLanguage`, `:6001`) runs `synchronizeLanguagePack` for the pack and its base, then sets
  `language_pack_id`.
- **The suggestion** is the option `suggested_language_pack_id`, followed by `getLanguagePackInfo` (`:9713-9725`).
  - The chat list offers it in a popup (`MainController.java:1161-1200`).
  - It is not offered when it is the language in use or the one offered last time. That last one is kept for the whole
    app (`Settings.java:5847-5851`).
- `updateLanguagePackStrings` is taken only for its own target (`Tdlib.java:8896-8901`).

## 5. TDLib 1.8.71

- **The connection's language.** `language_pack_id` and `localization_target` go into the MTProto header and re-init the
  connection (`OptionManager.cpp:696-711`). This is what iOS's `updateApiEnvironment` and Desktop's
  `changeIdAndReInitConnection` do.
- **The suggestion** is the option `suggested_language_pack_id`, from the config's `suggested_lang_code`
  (`ConfigManager.cpp:1226-1230`).
- **Packs.**
  - Every instance shares one database per path.
  - TDLib itself fetches the pack in use and its base and keeps them up to date (`LanguagePackManager.cpp:378-421,
    472-540`).
  - `getLanguagePackStrings(id, [])` answers from the database, or downloads the whole pack (`:1094-1163`).
  - The rest is in [localization.md](../../design/localization.md).
- **Countries** (`CountryInfoManager.cpp`).
  - `getCountries` is in the language of the instance's pack (`:188-193`, `LanguagePackManager.cpp:265-309`): its
    two-letter code; for a longer code, its base or plural code; `en` otherwise.
  - The list is fetched with a hash and kept in memory for the process (`:424-470`):
    - every instance shares it;
    - it is dropped when the last instance closes (`:140-149`);
    - nothing is written to disk;
    - after an error it is not asked again for 1-2 minutes.
  - `getPhoneNumberInfoSync` needs `getCountries` called once after the language changes (`td_api.tl`).

## 6. Kotogram now, for comparison

- **`feature:language:{domain,data,impl}`** ([localization.md](../../design/localization.md)):
  - `LanguageRepository` is a root singleton with `state` (Loading, Bundled, `Loaded(pack)`) and `apply(id)`.
  - `DefaultLanguageRepository`:
    - reads the stored choice;
    - loads the pack and its base through `AppClient`;
    - follows updates and the system's per-app language.
  - `ChosenLanguageStore` keeps the chosen `LanguagePackInfo` as JSON in `app.preferences_pb`.
  - Every instance has `LanguageOptions` (`TdlibOptions`) and `LanguagePackUpdates`.
  - Every sign-in has `SuggestedLanguagePack` and `LanguageSuggestionRepository`.
  - `impl` holds `DefaultLocalizationSource` and `PackLocalization`, the adapters that `core:resources`' port reads.
- **`feature:auth:{domain,data}`** has `CountryRepository`, in the sign-in's scope and with `AuthError`:
  - `getCountries`;
  - `getCountryCode`;
  - `getPhoneNumberInfo`, which also knows the test DC's numbers.

## 7. What the stage builds (built on 2026-12-05 with the answers of §8)

**Kept as decided in November:**

- the `macos` pack;
- English bundled;
- the sign-in's "Continue in …";
- the system's per-app language followed;
- the splash with English after 3 s;
- the whole pack in memory;
- TDLib's database as the only copy of the strings.

**`core:telegram:api`, package `localization`.** Names are iOS's; the data types are TDLib's.

- `LanguagePack(info, strings, baseStrings)` and `LanguageState` (Loading, Bundled, `Loaded(pack)`), moved from
  `feature:language:domain` as they were (§8.4).
- **`LocalizationRepository`**, at the root:
  - `state: StateFlow<LanguageState>`;
  - `synchronizedLocalizationListState(): Flow<LocalizationTargetInfo>`: TDLib's local list at once, then the server's,
    and the local one again after a switch or a removal;
  - `requestLocalizationPreview(id)`: `getLanguagePackInfo`;
  - `downloadAndApplyLocalization(id)`;
  - `removeSavedLocalization(id)`: `deleteLanguagePack`.
- **`SuggestedLocalizationRepository`**, in both scopes: `currentlySuggestedLocalization(extractKeys)` and
  `markSuggestedLocalizationAsSeen(id)`. It gives `SuggestedLocalizationInfo(languagePackId, extractedEntries,
  availableLocalizations)`, as iOS's: the asked keys in that pack and every language of the target.
  - The sign-in's offers the server's suggestion unless it is the language in use, as before.
  - The account's also leaves out English and the last suggestion seen, as iOS's chat list and macOS.
- **`CountryRepository`**, in both scopes, as iOS's two engines: `getCountriesList`, `getCountryCode`,
  `getPhoneNumberInfo`.
- Errors are `TelegramError`.

**`core:telegram:impl`:**

- `DefaultLocalizationRepository`, a single:
  - the choice stays in `app.preferences_pb` (`ChosenLanguageStore`);
  - the pack and its base load through `AppClient`;
  - updates are applied;
  - the system's per-app language is followed through `PlatformLanguage`, an expect/actual in `di`.
- `SuggestedLocalizationStore`: the last suggestion seen, one for the whole app in `app.preferences_pb` (§8.2).
- `LocalizationOptions : TdlibOptions` for every instance: the `macos` target, the database path and
  `language_pack_id`.
- `ManagedLocalizationUpdates : ManagedOperation` for every instance, as iOS's `managedLocalizationUpdatesOperations`:
  it passes `updateLanguagePackStrings` to the repository.
- In each scope: `SuggestedLanguagePack`, which follows the instance's `suggested_language_pack_id`, and
  `DefaultCountryRepository`; `DefaultSuggestedLocalizationRepository` for an account,
  `UnauthorizedSuggestedLocalizationRepository` for a sign-in.
- **Countries are cached only by TDLib, in memory.** This differs from iOS's stored list, because TDLib is the source of
  truth. A sign-in can't work offline anyway.
- Moved as they were, having no iOS counterpart: `AndroidPlatformLanguage`, `IosPlatformLanguage` and the test DC's
  numbers (`PhoneNumberInfo.orTestNumber`).

**`core:resources`** builds `Localization` from `LanguageState`, as TelegramPresentationData builds
`PresentationStrings`:

- `PackLocalization` and `LanguageState.toLocalization()` moved in.
- The `LocalizationSource` port is gone: `shared`'s `App` reads `LocalizationRepository.state`, as iOS's
  `SharedAccountContextImpl` holds `presentationData`.

**Removed:**

- `feature:language:*`;
- `feature:auth`'s `CountryRepository` and `DefaultCountryRepository`: its screens take `core:telegram`'s.

**Not in this stage:**

- the screens: the language list in settings and the after-login offer's dialog;
- custom packs and `t.me/setlanguage` links;
- Android 14's `setOverrideLocaleConfig`.

## 8. The developer's answers (2026-12-05)

1. **What to build now:** all of it. The settings' list of languages, with preview and removal, and the data for the
   after-login offer. Their screens come later.
2. **Where "seen" is kept:** once for the app, as Telegram X.
3. **The split and names:** a root `LocalizationRepository` plus scoped `SuggestedLocalizationRepository` and
   `CountryRepository`, with iOS's method names.
4. **The entity:** today's `LanguagePack(info, strings, baseStrings)` and `LanguageState(Loading, Bundled, Loaded)`,
   moved into `core:telegram`.
