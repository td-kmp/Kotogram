package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.TonConnectSession
import io.xbot.tdlib.api.TonNfts
import io.xbot.tdlib.api.TonTransactions
import io.xbot.tdlib.api.TonWalletGaslessTransfersInfo
import io.xbot.tdlib.api.TonWalletState
import io.xbot.tdlib.api.TonWalletTransactions
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal class WalletState(
    val tonWalletState: TonWalletState? = null,
    val gaslessTransfersInfo: TonWalletGaslessTransfersInfo? = null,
    val walletTransactions: PersistentMap<TonTransactionsKey, TonWalletTransactions> = persistentMapOf(),
    val tonTransactions: PersistentMap<TonTransactionsKey, TonTransactions> = persistentMapOf(),
    val nfts: PersistentMap<Unit, TonNfts> = persistentMapOf(),
    val tonConnectSessions: List<TonConnectSession>? = null,
) {
    @Suppress("LongParameterList")
    fun copy(
        tonWalletState: TonWalletState? = this.tonWalletState,
        gaslessTransfersInfo: TonWalletGaslessTransfersInfo? = this.gaslessTransfersInfo,
        walletTransactions: PersistentMap<TonTransactionsKey, TonWalletTransactions> = this.walletTransactions,
        tonTransactions: PersistentMap<TonTransactionsKey, TonTransactions> = this.tonTransactions,
        nfts: PersistentMap<Unit, TonNfts> = this.nfts,
        tonConnectSessions: List<TonConnectSession>? = this.tonConnectSessions,
    ) = WalletState(tonWalletState, gaslessTransfersInfo, walletTransactions, tonTransactions, nfts, tonConnectSessions)
}
