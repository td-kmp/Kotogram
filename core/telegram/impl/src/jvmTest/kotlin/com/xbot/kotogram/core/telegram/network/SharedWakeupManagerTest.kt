package com.xbot.kotogram.core.telegram.network

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import io.xbot.tdlib.api.OptionValueBoolean
import io.xbot.tdlib.api.SetOption
import io.xbot.tdlib.api.SetTdlibParameters
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertTrue

class SharedWakeupManagerTest {
    private val root = Files.createTempDirectory("kotogram-wakeup").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun thePrimaryIsOnlineOnlyWhileTheAppIsInFront() = runTelegram(tdLib, root) {
        val client = clientOf(signIn(userId = 1).id)
        awaitCondition { online(client) == true }

        foreground.value = false

        awaitCondition { online(client) == false }
    }

    @Test
    fun aSignInGetsOnlineBeforeItsParameters() = runTelegram(tdLib, root) {
        val requests = tdLib.requestsOf(clientOf(awaitAuth().id))

        val online = requests.indexOfFirst {
            it is SetOption && it.name == ONLINE &&
                it.value == OptionValueBoolean(true)
        }
        assertTrue(online in 0..<requests.indexOfFirst { it is SetTdlibParameters })
    }

    @Test
    fun anotherSignInLeavesThePrimaryOnline() = runTelegram(tdLib, root) {
        val primary = clientOf(signIn(userId = 1).id)
        awaitCondition { online(primary) == true }

        accounts.beginNewAuth()
        val auth = clientOf(awaitAuth().id)

        awaitCondition { online(auth) == true }
        assertTrue(online(primary) == true)
    }

    @Test
    fun onlyTheCurrentOfTwoAccountsIsOnline() = runTelegram(tdLib, root) {
        val first = clientOf(signIn(userId = 1).id)
        val second = clientOf(signIn(userId = 2).id)

        awaitCondition { online(first) == false && online(second) == true }
    }

    private fun online(client: Int): Boolean? = tdLib.requestsOf(client)
        .filterIsInstance<SetOption>()
        .lastOrNull { it.name == ONLINE }
        ?.let { (it.value as? OptionValueBoolean)?.value }

    private companion object {
        const val ONLINE = "online"
    }
}
