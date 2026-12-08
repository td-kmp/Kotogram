package com.xbot.kotogram.core.telegram.network

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.ConnectionStateReady
import io.xbot.tdlib.api.NetworkType
import io.xbot.tdlib.api.NetworkTypeMobile
import io.xbot.tdlib.api.NetworkTypeWiFi
import io.xbot.tdlib.api.SetNetworkType
import io.xbot.tdlib.api.SetTdlibParameters
import kotlinx.coroutines.delay
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ManagedNetworkTypeTest {
    private val root = Files.createTempDirectory("kotogram-network").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun anInstanceGetsTheNetworkTypeBeforeItsParameters() = runTelegram(tdLib, root, networkType = NetworkTypeWiFi) {
        val requests = tdLib.requestsOf(clientOf(awaitAuth().id))

        val type = requests.indexOfFirst { it is SetNetworkType && it.type == NetworkTypeWiFi }
        assertTrue(type in 0..<requests.indexOfFirst { it is SetTdlibParameters })
    }

    @Test
    fun everyChangeOfTheNetworkReachesEveryInstanceEvenWithTheSameType() = runTelegram(tdLib, root) {
        val account = clientOf(signIn(userId = 1).id)
        accounts.beginNewAuth()
        val auth = clientOf(awaitAuth().id)

        repeat(2) { networkTypes.emit(NetworkTypeMobile) }

        awaitCondition { types(account, NetworkTypeMobile) == 2 && types(auth, NetworkTypeMobile) == 2 }
    }

    @Test
    fun onlyAnInstanceThatIsNotReadyGetsTheTypeAgainAtTheFront() = runTelegram(tdLib, root) {
        val account = clientOf(signIn(userId = 1).id)
        accounts.beginNewAuth()
        val auth = clientOf(awaitAuth().id)
        tdLib.setConnectionState(account, ConnectionStateReady)
        val repository = accounts.active.value.accounts.single().test.networkRepository
        awaitCondition { repository.networkState.value == ConnectionStateReady }
        val sentToAccount = types(account, NetworkTypeWiFi)
        val sentToAuth = types(auth, NetworkTypeWiFi)

        val wakeupManager = graph.defaultSharedWakeupManager
        foreground.value = false
        awaitCondition { !wakeupManager.inForeground.value }
        foreground.value = true

        awaitCondition { types(auth, NetworkTypeWiFi) > sentToAuth }
        delay(100)
        assertEquals(sentToAuth + 1, types(auth, NetworkTypeWiFi))
        assertEquals(sentToAccount, types(account, NetworkTypeWiFi))
    }

    private fun types(
        client: Int,
        type: NetworkType,
    ): Int = tdLib.requestsOf(client).count { it is SetNetworkType && it.type == type }
}
