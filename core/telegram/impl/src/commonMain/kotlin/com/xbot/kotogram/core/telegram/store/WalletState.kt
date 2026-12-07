package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.TonConnectSession
import io.xbot.tdlib.api.TonNfts
import io.xbot.tdlib.api.TonTransactions
import io.xbot.tdlib.api.TonWalletGaslessTransfersInfo
import io.xbot.tdlib.api.TonWalletState
import io.xbot.tdlib.api.TonWalletTransactions
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal data class WalletState(
    val tonWalletState: TonWalletState? = null,
    val gaslessTransfersInfo: TonWalletGaslessTransfersInfo? = null,
    val tonConnectSessions: List<TonConnectSession>? = null,
) : StoreState()
