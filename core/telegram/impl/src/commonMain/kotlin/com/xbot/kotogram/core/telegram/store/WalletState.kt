package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.TonConnectSession
import io.xbot.tdlib.api.TonNft
import io.xbot.tdlib.api.TonNfts
import io.xbot.tdlib.api.TonTransaction
import io.xbot.tdlib.api.TonTransactions
import io.xbot.tdlib.api.TonWalletGaslessTransfersInfo
import io.xbot.tdlib.api.TonWalletState
import io.xbot.tdlib.api.TonWalletTransaction
import io.xbot.tdlib.api.TonWalletTransactions
import io.xbot.tdlib.api.TransactionDirection
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf

internal data class WalletState(
    val tonWalletState: TonWalletState? = null,
    val gaslessTransfersInfo: TonWalletGaslessTransfersInfo? = null,
    val tonConnectSessions: List<TonConnectSession>? = null,
    val walletTransactions:
    PersistentMap<TransactionDirection?, ListSlot<TonWalletTransaction, TonWalletTransactions>> =
        persistentMapOf(),
    val tonTransactions: PersistentMap<TransactionDirection?, ListSlot<TonTransaction, TonTransactions>> =
        persistentMapOf(),
    val nfts: PersistentMap<Unit, ListSlot<TonNft, TonNfts>> = persistentMapOf(),
    val tonConnectSessionsToDisconnect: PersistentSet<Long> = persistentSetOf(),
) : StoreState()
