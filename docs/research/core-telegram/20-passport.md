# Stage 20: Telegram Passport

The roadmap's stage 20, after iOS's `TelegramEngine.SecureId`.

## 1. Telegram for iOS and TDLib

- iOS (`TelegramEngine/SecureId/*`): request functions, `accessSecureId` with the password, the form, saving and
  deleting values, uploading files, granting access; iOS encrypts and decrypts the values itself.
- TDLib 1.8.71: `getPassportElement`, `getAllPassportElements`, `setPassportElement` (each with the password; TDLib
  does the crypto), `deletePassportElement`, `getPreferredCountryLanguage`, the email's verification
  (`sendEmailAddressVerificationCode`, `resendEmailAddressVerificationCode`, `checkEmailAddressVerificationCode`), the
  authorization form (`getPassportAuthorizationForm`, `getPassportAuthorizationFormAvailableElements`,
  `sendPassportAuthorizationForm`); the phone's verification is stage 11's `sendPhoneNumberCode` with a type;
  `setPassportElementErrors` is for bots. No updates: nothing to keep live.

## 2. Built (2026-12-06)

- `secureid.SecureIdRepository` (iOS's name) with TDLib's requests; the password is passed per request and never kept.
