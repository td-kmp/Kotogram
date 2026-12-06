# Stage 19: importing history

The roadmap's stage 19, after iOS's `TelegramEngine.HistoryImport`.

## 1. Telegram for iOS and TDLib

- iOS (`TelegramEngineHistoryImport.swift`): `getInfo` (what a file's head says), `checkPeerImport`, `initSession`,
  `uploadMedia` with its progress, `startImport`.
- TDLib 1.8.71: `getMessageFileType(message_file_head)`, `getMessageImportConfirmationText(chat_id)`,
  `importMessages(chat_id, message_file, attached_files)`, which uploads the files and imports them in one request.
  No progress of an import: only each file's `updateFile`.
- Telegram X has no import.

## 2. The developer's answer and what was built (2026-12-06)

- Requests only: `messages.HistoryImportRepository` with TDLib's three requests. TDLib has no import progress, unlike
  iOS's `uploadMedia`; this is recorded as a finding.
