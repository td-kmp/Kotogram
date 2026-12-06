package com.xbot.kotogram.core.telegram.wallet

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.appending
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.PageLoader
import com.xbot.kotogram.core.telegram.store.TonTransactionsKey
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
import io.xbot.tdlib.api.TonNfts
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
internal class DefaultWalletRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : WalletRepository {
    private val walletTransactions = PageLoader(
        store = store,
        pages = { it.wallet.walletTransactions },
        withPages = { state, pages -> state.copy(wallet = state.wallet.copy(walletTransactions = pages)) },
        nextOffset = TonWalletTransactions::nextOffset,
        appending = TonWalletTransactions::appending,
    ) { key, offset ->
        client.request(GetTonWalletTransactions(direction = key.direction, offset = offset, limit = PAGE))
    }

    private val tonTransactions = PageLoader(
        store = store,
        pages = { it.wallet.tonTransactions },
        withPages = { state, pages -> state.copy(wallet = state.wallet.copy(tonTransactions = pages)) },
        nextOffset = TonTransactions::nextOffset,
        appending = TonTransactions::appending,
    ) { key, offset -> client.request(GetTonTransactions(direction = key.direction, offset = offset, limit = PAGE)) }

    private val nfts = PageLoader(
        store = store,
        pages = { it.wallet.nfts },
        withPages = { state, pages -> state.copy(wallet = state.wallet.copy(nfts = pages)) },
        nextOffset = TonNfts::nextOffset,
        appending = TonNfts::appending,
    ) { _, offset -> client.request(GetTonWalletNfts(offset = offset, limit = PAGE)) }

    // Workaround: TDLib sends the wallet's state and gasless transfers only after they were loaded once.
    override fun tonWalletState(): Flow<TonWalletState?> = flow {
        if (store.state.value.wallet.tonWalletState == null) client.request(LoadTonWalletState)
        emitAll(store.state.map { it.wallet.tonWalletState }.distinctUntilChanged { old, new -> old === new })
    }

    override fun tonWalletGaslessTransfersInfo(): Flow<TonWalletGaslessTransfersInfo?> = flow {
        if (store.state.value.wallet.gaslessTransfersInfo == null) client.request(LoadTonWalletGaslessTransfersInfo)
        emitAll(store.state.map { it.wallet.gaslessTransfersInfo }.distinctUntilChanged { old, new -> old === new })
    }

    override fun tonWalletTransactions(direction: TransactionDirection?): Flow<TonWalletTransactions?> =
        walletTransactions.view(TonTransactionsKey(direction))

    override suspend fun loadMoreTonWalletTransactions(
        direction: TransactionDirection?,
    ): Either<TelegramError, Boolean> = walletTransactions.loadMore(TonTransactionsKey(direction))

    override fun tonTransactions(direction: TransactionDirection?): Flow<TonTransactions?> =
        tonTransactions.view(TonTransactionsKey(direction))

    override suspend fun loadMoreTonTransactions(direction: TransactionDirection?): Either<TelegramError, Boolean> =
        tonTransactions.loadMore(TonTransactionsKey(direction))

    override fun tonWalletNfts(): Flow<TonNfts?> = nfts.view(Unit)

    override suspend fun loadMoreTonWalletNfts(): Either<TelegramError, Boolean> = nfts.loadMore(Unit)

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
    ).onRight { walletTransactions.refresh { true } }

    override suspend fun sendTonWalletTransaction(
        regularTransactionData: ByteArray,
        gaslessTransactionData: ByteArray,
    ): Either<TelegramError, TonWalletTransferResult> = client.request(
        SendTonWalletTransaction(
            regularTransactionData = regularTransactionData,
            gaslessTransactionData = gaslessTransactionData,
        ),
    ).onRight { walletTransactions.refresh { true } }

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
