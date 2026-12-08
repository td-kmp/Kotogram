package com.xbot.kotogram.core.telegram.wallet

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.InputTonWalletCardSticker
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
import kotlinx.coroutines.flow.Flow

@Suppress("TooManyFunctions")
interface WalletRepository {
    fun tonWalletState(): Flow<Loadable<TonWalletState>>

    fun tonWalletGaslessTransfersInfo(): Flow<Loadable<TonWalletGaslessTransfersInfo>>

    fun tonWalletTransactionsContext(
        direction: TransactionDirection?,
    ): PagedContext<TonWalletTransaction, TonWalletTransactions>

    fun tonTransactionsContext(direction: TransactionDirection?): PagedContext<TonTransaction, TonTransactions>

    fun tonWalletNftsContext(): PagedContext<TonNft, TonNfts>

    @Suppress("LongParameterList")
    suspend fun sendTonWalletTransfer(
        userId: Long,
        address: String,
        amount: Long,
        comment: String,
        isCommentEncrypted: Boolean,
        sendingId: Int,
        regularTransferData: ByteArray,
        gaslessTransferData: ByteArray,
    ): Either<TelegramError, TonWalletTransferResult>

    suspend fun sendTonWalletTransaction(
        regularTransactionData: ByteArray,
        gaslessTransactionData: ByteArray,
    ): Either<TelegramError, TonWalletTransferResult>

    suspend fun getTonWalletTransaction(transactionId: String): Either<TelegramError, TonWalletTransaction>

    suspend fun getTonWalletTransactionByMsgHash(msgHash: String): Either<TelegramError, TonWalletTransaction>

    suspend fun checkWalletBotBalance(): Either<TelegramError, WalletBotBalance>

    suspend fun getUserTonWalletAddresses(userIds: List<Long>): Either<TelegramError, UserTonWalletAddresses>

    suspend fun createUserTonWallet(userId: Long): Either<TelegramError, UserTonWalletAddress>

    suspend fun getAddressTonWallet(address: String): Either<TelegramError, UserTonWalletAddress>

    suspend fun getTonWalletSecretPhrase(password: String): Either<TelegramError, TonWalletSecretPhrase>

    suspend fun getTonWalletOwnershipProofChallenge(): Either<TelegramError, TonWalletOwnershipProofChallenge>

    suspend fun enableTonWalletBackup(
        secretPhrase: String,
        proof: TonWalletOwnershipProof,
    ): Either<TelegramError, Unit>

    suspend fun disableTonWalletBackup(password: String): Either<TelegramError, Unit>

    suspend fun disableTonWalletBackupWithProof(proof: TonWalletOwnershipProof): Either<TelegramError, Unit>

    suspend fun deleteTonWallet(password: String): Either<TelegramError, Unit>

    suspend fun replaceTonWallet(
        password: String,
        anchorPublicKey: ByteArray,
        proof: TonWalletOwnershipProof,
    ): Either<TelegramError, Unit>

    suspend fun getTonWalletCardBackgroundGiftCollectionNames(): Either<TelegramError, UpgradedGiftCollectionNames>

    suspend fun setTonWalletCardStickers(
        stickers: List<InputTonWalletCardSticker>,
        backgroundNftAddress: String,
    ): Either<TelegramError, TonWalletCard>

    suspend fun sendTonCenterApiRequest(
        endpoint: String,
        type: TonCenterApiRequestType,
    ): Either<TelegramError, String>

    suspend fun getTonCenterStreamingApiUrl(): Either<TelegramError, TonCenterStreamingApiUrl>
}
