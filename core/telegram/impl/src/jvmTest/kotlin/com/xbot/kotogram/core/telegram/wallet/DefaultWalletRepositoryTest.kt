package com.xbot.kotogram.core.telegram.wallet

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.account.values
import io.xbot.tdlib.api.GetTonConnectSessions
import io.xbot.tdlib.api.GetTonWalletTransactions
import io.xbot.tdlib.api.LoadTonWalletState
import io.xbot.tdlib.api.SendTonWalletTransaction
import io.xbot.tdlib.api.TonConnectManifestFailed
import io.xbot.tdlib.api.TonConnectSession
import io.xbot.tdlib.api.TonConnectSessionStatePending
import io.xbot.tdlib.api.TonConnectSessionStateReady
import io.xbot.tdlib.api.TonConnectSessions
import io.xbot.tdlib.api.TonWalletState
import io.xbot.tdlib.api.TonWalletTransaction
import io.xbot.tdlib.api.TonWalletTransactionStateSucceeded
import io.xbot.tdlib.api.TonWalletTransactionTypeKeyChange
import io.xbot.tdlib.api.TonWalletTransactions
import io.xbot.tdlib.api.TonWalletTransferResult
import io.xbot.tdlib.api.UpdateTonWalletState
import io.xbot.tdlib.api.UpdateTonWalletTonConnectSession
import io.xbot.tdlib.api.UpdateTonWalletTonConnectSessionDisconnectRequired
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertTrue

class DefaultWalletRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-wallet").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theWalletIsLoadedOnceAndItsTransactionsComeBackAfterATransfer() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val first = GetTonWalletTransactions(limit = 50)
        tdLib.results[first] = TonWalletTransactions(transactions = [transaction("a")])
        tdLib.results[SendTonWalletTransaction(regularTransactionData = byteArrayOf(1))] = TonWalletTransferResult()
        val wallet = account.test.walletRepository

        watching(wallet.tonWalletState().values()) { state ->
            tdLib.sendUpdate(client, UpdateTonWalletState(TonWalletState(address = "EQ", gramAmount = 5)))
            state.first { it?.address == "EQ" }
        }
        assertTrue(LoadTonWalletState in tdLib.requestsOf(client))
        val transactions = wallet.tonWalletTransactionsContext(direction = null).viewed()
        transactions.state.first { it.items.size == 1 }
        tdLib.results[first] = TonWalletTransactions(transactions = [transaction("b"), transaction("a")])
        wallet.sendTonWalletTransaction(byteArrayOf(1), byteArrayOf())

        transactions.state.first { state -> state.items.map { it.id } == ["b", "a"] }
        transactions.close()
    }

    @Test
    fun tonConnectSessionsFollowTdlibAndThisAccountsDisconnections() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[GetTonConnectSessions] = TonConnectSessions(sessions = [session(1, TonConnectSessionStateReady)])
        val tonConnect = account.test.tonConnectRepository

        watching(tonConnect.tonConnectSessionsToDisconnect) { toDisconnect ->
            watching(tonConnect.tonConnectSessions().values()) { sessions ->
                sessions.first { it?.size == 1 }
                tdLib.sendUpdate(client, UpdateTonWalletTonConnectSession(session(2, TonConnectSessionStatePending)))
                sessions.first { list -> list?.map { it.id } == listOf(1L, 2L) }
                tonConnect.disconnectTonConnectSession(1, byteArrayOf())
                sessions.first { list -> list?.map { it.id } == listOf(2L) }
            }
            tdLib.sendUpdate(client, UpdateTonWalletTonConnectSessionDisconnectRequired(sessionIds = [2]))
            toDisconnect.first { it == setOf(2L) }
            tonConnect.acknowledgeTonConnectSessionsToDisconnect([2L])
            toDisconnect.first { it?.isEmpty() == true }
        }
    }

    private fun transaction(id: String) = TonWalletTransaction(
        id = id,
        state = TonWalletTransactionStateSucceeded(),
        type = TonWalletTransactionTypeKeyChange,
    )

    private fun session(
        id: Long,
        state: io.xbot.tdlib.api.TonConnectSessionState,
    ) = TonConnectSession(id = id, manifest = TonConnectManifestFailed, state = state)
}
