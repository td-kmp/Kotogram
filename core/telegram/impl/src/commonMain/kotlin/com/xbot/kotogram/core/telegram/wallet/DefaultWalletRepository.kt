package com.xbot.kotogram.core.telegram.wallet

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.cached
import com.xbot.kotogram.core.telegram.extensions.offsetContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.reloadingWalletTransactions
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.CheckWalletBotBalance
import io.xbot.tdlib.api.CreateUserTonWallet
import io.xbot.tdlib.api.DeleteTonWallet
import io.xbot.tdlib.api.DisableTonWalletBackup
import io.xbot.tdlib.api.DisableTonWalletBackupWithProof
import io.xbot.tdlib.api.EnableTonWalletBackup
import io.xbot.tdlib.api.GetAddressTonWallet
import io.xbot.tdlib.api.GetTonCenterStreamingApiUrl
import io.xbot.tdlib.api.GetTonTransactions
import io.xbot.tdlib.api.GetTonWalletCardBackgroundGiftCollectionNames
import io.xbot.tdlib.api.GetTonWalletNfts
import io.xbot.tdlib.api.GetTonWalletOwnershipProofChallenge
import io.xbot.tdlib.api.GetTonWalletSecretPhrase
import io.xbot.tdlib.api.GetTonWalletTransaction
import io.xbot.tdlib.api.GetTonWalletTransactionByMsgHash
import io.xbot.tdlib.api.GetTonWalletTransactions
import io.xbot.tdlib.api.GetUserTonWalletAddresses
import io.xbot.tdlib.api.InputTonWalletCardSticker
import io.xbot.tdlib.api.LoadTonWalletGaslessTransfersInfo
import io.xbot.tdlib.api.LoadTonWalletState
import io.xbot.tdlib.api.ReplaceTonWallet
import io.xbot.tdlib.api.SendTonCenterApiRequest
import io.xbot.tdlib.api.SendTonWalletTransaction
import io.xbot.tdlib.api.SendTonWalletTransfer
import io.xbot.tdlib.api.SetTonWalletCardStickers
import io.xbot.tdlib.api.TonCenterApiRequestType
import io.xbot.tdlib.api.TonCenterStreamingApiUrl
import io.xbot.tdlib.api.TonNft
import io.xbot.tdlib.api.TonNfts
import io.xbot.tdlib.api.TonTransaction
import io.xbot.tdlib.api.TonTransactions
import io.xbot.tdlib.api.TonWalletCard
import io.xbot.tdlib.api.TonWalletGaslessTransfersInfo
import io.xbot.tdlib.api.TonWalletOwnershipProof
import io.xbot.tdlib.api.TonWalletOwnershipProofChallenge
import io.xbot.tdlib.api.TonWalletSecretPhrase
import io.xbot.tdlib.api.TonWalletState
import io.xbot.tdlib.api.TonWalletTransaction
import io.xbot.tdlib.api.TonWalletTransactions
import io.xbot.tdlib.api.TonWalletTransferResult
import io.xbot.tdlib.api.TransactionDirection
import io.xbot.tdlib.api.UpgradedGiftCollectionNames
import io.xbot.tdlib.api.UserTonWalletAddress
import io.xbot.tdlib.api.UserTonWalletAddresses
import io.xbot.tdlib.api.WalletBotBalance
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

// Adapted from TelegramCore's TelegramEngine.Wallet; transactions come signed, the signing lives elsewhere.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultWalletRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : WalletRepository {
    // Workaround: TDLib sends the wallet's state and gasless transfers only after they were loaded once.
    override fun tonWalletState(): Flow<Loadable<TonWalletState>> =
        store.cached({ it.wallet.tonWalletState }) { client.request(LoadTonWalletState) }

    override fun tonWalletGaslessTransfersInfo(): Flow<Loadable<TonWalletGaslessTransfersInfo>> =
        store.cached({ it.wallet.gaslessTransfersInfo }) { client.request(LoadTonWalletGaslessTransfersInfo) }

    override fun tonWalletTransactionsContext(
        direction: TransactionDirection?,
    ): PagedContext<TonWalletTransaction, TonWalletTransactions> = store.offsetContext(
        key = direction,
        slots = { it.wallet.walletTransactions },
        setSlots = { copy(wallet = wallet.copy(walletTransactions = it)) },
        load = { client.request(GetTonWalletTransactions(direction = direction, offset = it, limit = PAGE)) },
        items = TonWalletTransactions::transactions,
        nextOffset = TonWalletTransactions::nextOffset,
        identity = TonWalletTransaction::id,
    )

    override fun tonTransactionsContext(
        direction: TransactionDirection?,
    ): PagedContext<TonTransaction, TonTransactions> = store.offsetContext(
        key = direction,
        slots = { it.wallet.tonTransactions },
        setSlots = { copy(wallet = wallet.copy(tonTransactions = it)) },
        load = { client.request(GetTonTransactions(direction = direction, offset = it, limit = PAGE)) },
        items = TonTransactions::transactions,
        nextOffset = TonTransactions::nextOffset,
        identity = TonTransaction::id,
    )

    override fun tonWalletNftsContext(): PagedContext<TonNft, TonNfts> = store.offsetContext(
        key = Unit,
        slots = { it.wallet.nfts },
        setSlots = { copy(wallet = wallet.copy(nfts = it)) },
        load = { client.request(GetTonWalletNfts(offset = it, limit = PAGE)) },
        items = TonNfts::nfts,
        nextOffset = TonNfts::nextOffset,
        identity = TonNft::address,
    )

    override suspend fun sendTonWalletTransfer(
        userId: Long,
        address: String,
        amount: Long,
        comment: String,
        isCommentEncrypted: Boolean,
        sendingId: Int,
        regularTransferData: ByteArray,
        gaslessTransferData: ByteArray,
    ): Either<TelegramError, TonWalletTransferResult> = client.request(
        SendTonWalletTransfer(
            userId = userId,
            address = address,
            amount = amount,
            comment = comment,
            isCommentEncrypted = isCommentEncrypted,
            sendingId = sendingId,
            regularTransferData = regularTransferData,
            gaslessTransferData = gaslessTransferData,
        ),
    ).onRight { store.update { it.copy(wallet = it.wallet.reloadingWalletTransactions()) } }

    override suspend fun sendTonWalletTransaction(
        regularTransactionData: ByteArray,
        gaslessTransactionData: ByteArray,
    ): Either<TelegramError, TonWalletTransferResult> = client.request(
        SendTonWalletTransaction(
            regularTransactionData = regularTransactionData,
            gaslessTransactionData = gaslessTransactionData,
        ),
    ).onRight { store.update { it.copy(wallet = it.wallet.reloadingWalletTransactions()) } }

    override suspend fun getTonWalletTransaction(transactionId: String): Either<TelegramError, TonWalletTransaction> =
        client.request(GetTonWalletTransaction(transactionId = transactionId))

    override suspend fun getTonWalletTransactionByMsgHash(
        msgHash: String,
    ): Either<TelegramError, TonWalletTransaction> = client.request(GetTonWalletTransactionByMsgHash(msgHash = msgHash))

    override suspend fun checkWalletBotBalance(): Either<TelegramError, WalletBotBalance> =
        client.request(CheckWalletBotBalance)

    override suspend fun getUserTonWalletAddresses(userIds: List<Long>): Either<TelegramError, UserTonWalletAddresses> =
        client.request(GetUserTonWalletAddresses(userIds = userIds))

    override suspend fun createUserTonWallet(userId: Long): Either<TelegramError, UserTonWalletAddress> =
        client.request(CreateUserTonWallet(userId = userId))

    override suspend fun getAddressTonWallet(address: String): Either<TelegramError, UserTonWalletAddress> =
        client.request(GetAddressTonWallet(address = address))

    override suspend fun getTonWalletSecretPhrase(password: String): Either<TelegramError, TonWalletSecretPhrase> =
        client.request(GetTonWalletSecretPhrase(password = password))

    override suspend fun getTonWalletOwnershipProofChallenge() = client.request(GetTonWalletOwnershipProofChallenge)

    override suspend fun enableTonWalletBackup(
        secretPhrase: String,
        proof: TonWalletOwnershipProof,
    ): Either<TelegramError, Unit> = client.request(
        EnableTonWalletBackup(secretPhrase = secretPhrase, proof = proof),
    ).map { }

    override suspend fun disableTonWalletBackup(password: String): Either<TelegramError, Unit> =
        client.request(DisableTonWalletBackup(password = password)).map { }

    override suspend fun disableTonWalletBackupWithProof(proof: TonWalletOwnershipProof): Either<TelegramError, Unit> =
        client.request(DisableTonWalletBackupWithProof(proof = proof)).map { }

    override suspend fun deleteTonWallet(password: String): Either<TelegramError, Unit> =
        client.request(DeleteTonWallet(password = password)).map { }

    override suspend fun replaceTonWallet(
        password: String,
        anchorPublicKey: ByteArray,
        proof: TonWalletOwnershipProof,
    ): Either<TelegramError, Unit> = client.request(
        ReplaceTonWallet(password = password, anchorPublicKey = anchorPublicKey, proof = proof),
    ).map { }

    override suspend fun getTonWalletCardBackgroundGiftCollectionNames() =
        client.request(GetTonWalletCardBackgroundGiftCollectionNames)

    override suspend fun setTonWalletCardStickers(
        stickers: List<InputTonWalletCardSticker>,
        backgroundNftAddress: String,
    ): Either<TelegramError, TonWalletCard> = client.request(
        SetTonWalletCardStickers(stickers = stickers, backgroundNftAddress = backgroundNftAddress),
    )

    override suspend fun sendTonCenterApiRequest(
        endpoint: String,
        type: TonCenterApiRequestType,
    ): Either<TelegramError, String> = client.request(
        SendTonCenterApiRequest(endpoint = endpoint, type = type),
    ).map { it.text }

    override suspend fun getTonCenterStreamingApiUrl(): Either<TelegramError, TonCenterStreamingApiUrl> =
        client.request(GetTonCenterStreamingApiUrl)

    private companion object {
        const val PAGE = 50
    }
}
