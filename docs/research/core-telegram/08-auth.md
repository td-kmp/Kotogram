# Stage 8 of `core:telegram`: signing in

Read on 2026-12-06:

- Telegram for iOS `4334a02` (2026-11-30);
- Telegram Desktop `df09f14` (2026-12-05);
- Telegram X `e220807` (2026-12-03);
- TDLib 1.8.71 `fb93d53`.

Line numbers are those commits'. Stage 1 already built the sign-in's lifecycle: the auth record, beginning, cancelling
and restarting a sign-in, switching to the new account, and keeping the server's login tokens
([01-accounts.md](01-accounts.md) §6). This stage is what is left: the sign-in's requests and their errors, today in
`feature:auth:{domain,data}`. It is the last old feature with a `domain` and a `data`
([telegram-core.md](../../design/telegram-core.md) §7.3).

## 1. Telegram for iOS

- **The engine of a sign-in is `TelegramEngineUnauthorized.Auth`** (`TelegramEngine/Auth/TelegramEngineAuth.swift:11-87`):
  - the QR token (`exportAuthTransferToken`, with the other accounts' user ids);
  - the password's data, and its recovery: request a code, check it, recover (`:23-47`);
  - `reportMissingCode` (`:55`), the passkey's login data (`:59`);
  - `state()`: `TelegramEngineAuthorizationState`, `.unauthorized(UnauthorizedAccountState)` or `.authorized` (`:6-9, 63`).
- **The requests are free functions taking the `UnauthorizedAccount`** (`Authorization.swift`):
  - `sendAuthorizationCode` (`:144`), `resendAuthorizationCode` (`:542`), `authorizeWithCode` (`:1017`);
  - `sendLoginEmailCode`, `verifyLoginEmailSetup`, `resetLoginEmail` (`:798, 878, 960`);
  - `authorizeWithPassword` (`:1148`), `loginWithRecoveredAccountData` (`:1355`);
  - `performAccountReset` (`:1440`), for a forgotten password without a recovery email;
  - `beginSignUp` and `signUpWithName`, which sets the photo or video after the account exists (`:1135, 1492`);
  - `authorizeWithPasskey` (`:1217`), `togglePreviousCodeEntry` (`:1579`).
  - A finished sign-in goes through `switchToAuthorizedAccount` (`:18`), which stage 1 follows.
- **Each request has its own error type** (`Authorization.swift`):
  - `AuthorizationCodeRequestError`: invalid phone number, limit exceeded, phone limit exceeded, banned, timeout,
    app outdated (`:8-16`);
  - `AuthorizationCodeVerificationError`: invalid code, limit exceeded, code expired, invalid email token or address
    (`:666-673`);
  - `AuthorizationPasswordVerificationError`, `PasswordRecoveryError`, `SignUpError` (invalid first or last name),
    `AuthorizationSendEmailCodeError`, `AuthorizationEmailVerificationError`, `AccountResetError` (`:1142, 1324, 1484`).
- **The state is iOS's own**, kept in Postbox (`SyncCore_UnauthorizedAccountState.swift:179-185`): phone entry, code
  entry (with the sent and next code types, `:17-28`), password, password recovery, awaiting an account reset, sign-up,
  payment.
- **The UI's sequence** (which screen comes next, QR or phone first) is TelegramUI's `AuthorizationSequenceController`,
  not TelegramCore's.
- **The signed-in account has an `Auth` of its own**, `TelegramEngine.Auth` (`TelegramEngineAuth.swift:89-284`):
  - two-step verification: settings, password, recovery email, password reset;
  - deleting the account, cancelling an account reset, invalidating login codes, passkeys.

## 2. Telegram Desktop

- One step per screen in `intro/`: start, QR, phone, code, email, password check, sign-up (`intro_*.cpp`).
- It starts with the QR code, as Kotogram does on the desktop.
- It speaks MTProto itself, so its requests don't map to TDLib's.

## 3. Telegram X

- Its login is described in [telegram-x-sessions.md](../telegram-x-sessions.md) §4. Adding an account reuses a slot.
  An existing number switches to its account. It never asks for a QR code on mobile.
- **The phone number's settings** (`Tdlib.java:6061-6080`):
  - no flash call; missed calls allowed;
  - the number may not be this phone's, and the phone's own number may be unknown;
  - no SMS Retriever;
  - Firebase only with its own SafetyNet key;
  - the stored login tokens.
- **What it sends:**
  - `setAuthenticationPhoneNumber`, `checkAuthenticationCode` and `resendAuthenticationCode`;
  - `sendAuthenticationFirebaseSms`;
  - the email's address and code;
  - the password, its recovery request and recovery (`PhoneController.java`, `PasswordController.java`).
  - No QR request on mobile, no account reset, no passkeys.
- `authorizationStateWaitPremiumPurchase` only counts as unauthorized (`Tdlib.java:1417`).

## 4. TDLib 1.8.71

- **The state machine is TDLib's** (`td_api.tl:222-281`): `WaitPhoneNumber`, `WaitPremiumPurchase`,
  `WaitEmailAddress`, `WaitEmailCode`, `WaitCode`, `WaitOtherDeviceConfirmation` (QR), `WaitRegistration`,
  `WaitPassword`, `Ready`, `LoggingOut`, `Closing` and `Closed`. Each carries what its screen needs, such as
  `authenticationCodeInfo` with the sent and next code types (`:79`).
- **Code types** (`:29-71`):
  - a Telegram message, SMS, an SMS word or phrase;
  - a call, a flash call, a missed call;
  - Fragment;
  - Firebase on Android or iOS.
- **The requests** (`:12717-12817`):
  - `setAuthenticationPhoneNumber` with `phoneNumberAuthenticationSettings`, whose `authentication_tokens` are the
    stored login tokens;
  - `requestQrCodeAuthentication` with the other accounts' user ids;
  - `checkAuthenticationCode` and `resendAuthenticationCode` (the reason: the user, or a failed verification);
  - `reportAuthenticationCodeMissing`, `sendAuthenticationFirebaseSms`;
  - email: `setAuthenticationEmailAddress`, `checkAuthenticationEmailCode` (a code, an Apple ID or a Google ID) and
    `resetAuthenticationEmailAddress`;
  - password: `checkAuthenticationPassword`, `requestAuthenticationPasswordRecovery`,
    `checkAuthenticationPasswordRecoveryCode`, `recoverAuthenticationPassword` (with a new password and hint);
  - `registerUser`;
  - Premium bought in a store: `checkAuthenticationPremiumPurchase` and `setAuthenticationPremiumPurchaseTransaction`;
  - passkeys (`getAuthenticationPasskeyParameters`, `checkAuthenticationPasskey`), `checkAuthenticationWebToken`, and
    `checkAuthenticationBotToken`.
- **`deleteAccount`** can be called in `WaitPassword` (`:17686`): it is the reset of an account whose password is
  forgotten.

## 5. Kotogram now, for comparison

- **`feature:auth:domain`:**
  - `AuthRepository`: the state, `isFirstSignIn`, and twelve requests.
  - One `AuthError`: invalid phone number, banned, invalid code, code expired, invalid password, invalid email, invalid
    name, too many attempts, unknown.
  - UI state: `LoginFlow` (QR or phone first), `LoginMethod`, `LoginEntry`, `EnteredPhoneNumber`.
- **`feature:auth:data`:**
  - `DefaultAuthRepository` in `UnauthorizedAccountScope`, with `TelegramError.toAuthError()`;
  - `GeneratedPhotos`, which sets the registration's photo once the account is ready;
  - `PlatformLoginFlow`.
- **What it misses against TDLib and the references:**
  - The stored login tokens never reach `setAuthenticationPhoneNumber`, though stage 1 keeps them. iOS and Telegram X
    send them.
  - It has no phone number settings, no `checkAuthenticationPasswordRecoveryCode`, no recovery with a new password,
    no `resetAuthenticationEmailAddress`, no `reportAuthenticationCodeMissing` and no account reset.

## 6. What maps to what

| iOS | TDLib | Kotogram now |
|---|---|---|
| `UnauthorizedAccountState` (Postbox) | `AuthorizationState` | TDLib's |
| `sendAuthorizationCode` | `setAuthenticationPhoneNumber` + settings and tokens | without settings or tokens |
| `authorizeWithCode`, `resendAuthorizationCode`, `reportMissingCode` | `checkAuthenticationCode`, `resendAuthenticationCode`, `reportAuthenticationCodeMissing` | the first two |
| `sendLoginEmailCode`, `verifyLoginEmailSetup`, `resetLoginEmail` | email's three | the first two |
| `authorizeWithPassword`, recovery's three | password's four | three, recovery without a new password |
| `performAccountReset` | `deleteAccount` in `WaitPassword` | — |
| `signUpWithName` (with the photo) | `registerUser`, then `setProfilePhoto` | the same |
| `exportAuthTransferToken` | `requestQrCodeAuthentication` | the same |
| `authorizeWithPasskey` | passkeys | — (official apps only) |
| `TelegramEngine.Auth` (signed in) | `getPasswordState`, `setPassword`, `deleteAccount`, … | — |
| `AuthorizationSequenceController` (TelegramUI) | — | `LoginFlow`, `LoginEntry` |

## 7. What the stage builds (built on 2026-12-06 with the answers of §9)

- **`core:telegram:api`, package `auth`:**
  - `UnauthorizedAuthRepository`, iOS's `TelegramEngineUnauthorized.Auth`, bound in `UnauthorizedAccountScope`:
    - TDLib's state;
    - TDLib's sign-in requests, the four of §9.3 included: `reportAuthenticationCodeMissing`,
      `resetAuthenticationEmailAddress`, `checkAuthenticationPasswordRecoveryCode` and `recoverAuthenticationPassword`
      with a new password, and `deleteAccount` while TDLib waits for the password (iOS's `performAccountReset`).
  - `AuthRepository`, iOS's `TelegramEngine.Auth`, bound in `AccountScope`:
    - two-step verification: the state, the password, the recovery email, recovery, reset, temporary passwords;
    - the login email;
    - deleting the account.
  - **Errors, iOS's type per request (§9.2):** `AuthorizationCodeRequestError`, `AuthorizationCodeVerificationError`,
    the email's three, `AuthorizationPasswordVerificationError`, `PasswordRecoveryError`, `SignUpError`,
    `AccountResetError` and the rest.
    - iOS's `timeout` cases are left out, since TDLib has no timeouts.
    - iOS's `awaitingAccountReset` state is `AccountResetError.AwaitingReset`, as TDLib stays in `WaitPassword`.
- **`core:telegram:impl`:**
  - `TelegramErrorExt` turns the server's errors into those cases, after iOS's mapping.
  - The registration's photo is set once the account is ready, as iOS's `signUpWithName`.
  - `AccountRepository.restartAuth` is public for leaving QR sign-in.
- **`feature:auth`:**
  - `domain` and `data` are gone.
  - `LoginFlow`, `LoginEntry`, `LoginMethod` and `EnteredPhoneNumber` are UI state in `impl`.
  - Screens show the message of their request's error.
  - "First sign-in" comes from `AccountRepository`.
- **The detekt rule** that kept `io.xbot.tdlib.client` in `core:telegram:impl` no longer excuses `feature:*:data`.
- **Not built:**
  - the phone number's settings and login tokens (§10);
  - screens for the new requests (the account reset, the code report, the email reset, a new password on recovery);
  - screens for `AuthRepository`.

## 8. Open for the developer (answered in §9)

1. **The area:** the sign-in only, or the signed-in account's `Auth` too (two-step verification, recovery email,
   deleting the account, login codes) for the settings screens to come.
2. **Errors:** iOS's type per request (`AuthorizationCodeRequestError`, `AuthorizationCodeVerificationError`, …), one
   `AuthError` as today, or `TelegramError` as it is.
3. **What else of TDLib's sign-in:** the account reset for a forgotten password, the "code didn't arrive" report, the
   email address reset, the password recovery with a new password.
4. **Names:** TDLib's requests as they are, as stage 5 chose for messages, or iOS's (`sendAuthorizationCode`,
   `authorizeWithCode`, …).

## 9. The developer's answers (2026-12-06)

1. **The area:** the sign-in and the signed-in account's `Auth` too, as iOS's two (`TelegramEngineUnauthorized.Auth`
   and `TelegramEngine.Auth`).
2. **Errors:** iOS's type per request.
3. **Also:** the account reset for a forgotten password, the "code didn't arrive" report, the login email's reset, and
   the password recovery with a new password.
4. **Names:** TDLib's requests as they are; the repositories and their bounds as iOS's.

## 10. A finding in tdlib-kmp (2026-12-06)

- **What blocks:** `PhoneNumberAuthenticationSettings.firebaseAuthenticationSettings` is generated non-null in
  1.8.71-1.0.0-alpha04. TDLib's schema says "for official Android and iOS applications only; pass null otherwise".
- **What it costs:** a third-party client can't send the settings at all. So `setAuthenticationPhoneNumber` still goes
  without them: no stored login tokens, which iOS and Telegram X send, and no missed calls.
- **What would fix it:** the field nullable in the library's generator
  ([td-kmp/tdlib-kmp#14](https://github.com/td-kmp/tdlib-kmp/issues/14), with 74 more fields of the same kind).

