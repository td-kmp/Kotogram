# Stage 21: the TON wallet

The roadmap's last stage, after iOS's `TelegramEngine.Wallet` and the TON parts of `Payments`.

## 1. Telegram for iOS

- `TelegramEngine/Wallet/*` (about 2,900 lines): the wallet's state and card, NFTs, the balance in the wallet bot,
  staking, gasless transfers, sending transfers, pending transfer messages, transactions, TON Connect
  (sessions, keys, the connect result, pending requests, claiming). It imports only Foundation, MtProtoKit, Postbox and
  TelegramApi: signing transactions happens outside TelegramCore.
- `Payments/Onramp.swift` (buying TON), `Payments/StarGiftOnchainOffer.swift` and `StarGiftOnchainSale.swift`
  (upgraded gifts traded on-chain).

## 2. TDLib 1.8.71 (with `getOption("can_use_ton_wallet")`)

- The wallet: `loadTonWalletState` with `updateTonWalletState`, `loadTonWalletGaslessTransfersInfo` with
  `updateTonWalletGaslessTransfersInfo`, addresses (`getUserTonWalletAddresses`, `getAddressTonWallet`,
  `createUserTonWallet`, `replaceTonWallet`, `deleteTonWallet`), the secret phrase and backups (with ownership proofs),
  transfers (`sendTonWalletTransfer`, `sendTonWalletTransaction`, both taking transaction data the app has signed),
  transactions (`getTonWalletTransactions`, by id or message hash; `getTonTransactions` for Telegram's own TON),
  NFTs (`getTonWalletNfts`), the card (`setTonWalletCardStickers`, `getTonWalletCardBackgroundGiftCollectionNames`),
  `checkWalletBotBalance`, the TON Center API (`sendTonCenterApiRequest`, `getTonCenterStreamingApiUrl`).
- TON Connect: sessions (`getTonConnectSessions`, `updateTonWalletTonConnectSession`,
  `updateTonWalletTonConnectSessionDisconnectRequired`), creating one, the connect result, the wallet client id,
  pending requests, claiming and answering them, the next event id, disconnecting.
- Buying TON (on-ramp): providers, base currencies, availability, limits, a quote, a payment session.
- Upgraded gifts on-chain: purchase offers (send, cancel, accept, decline) and the listing, delisting and purchase
  transactions.

## 3. The developer's answers (2026-12-06)

- TDLib's side only: signing (keys from the secret phrase, BOCs, Ed25519) becomes a module of its own later, after a
  research of the libraries, as the calls' media engine; iOS keeps it outside TelegramCore too.
- By iOS's files: `wallet.WalletRepository` and `wallet.TonConnectRepository`, `payments.OnRampRepository`, and the
  gifts' on-chain offers in `StarGiftOfferRepository`.

## 4. Built

- `WalletRepository`: the wallet's state and gasless transfers (TDLib sends their updates after a first
  `loadTonWalletState` and `loadTonWalletGaslessTransfersInfo`, so the views load them once), the wallet's and
  Telegram's TON transactions and the NFTs as live pages (a sent transfer or transaction asks the wallet's
  transactions again), addresses, creating, replacing and deleting the wallet, the secret phrase and backups with
  ownership proofs, the card, the wallet bot's balance, the TON Center API.
- `TonConnectRepository`: the sessions as a store view (`updateTonWalletTonConnectSession` changes or adds one,
  disconnecting takes one out), the sessions TDLib asks to disconnect as events, the connect result, pending requests,
  claiming and answering them, the next event id.
- `OnRampRepository`: providers, base currencies, availability, limits, quotes, payment sessions.
- `StarGiftOfferRepository`: on-chain purchase offers and the purchase, listing and delisting transactions.
