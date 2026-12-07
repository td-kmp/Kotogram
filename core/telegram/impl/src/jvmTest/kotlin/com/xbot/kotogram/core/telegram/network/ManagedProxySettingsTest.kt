package com.xbot.kotogram.core.telegram.network

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import io.xbot.tdlib.api.AddProxy
import io.xbot.tdlib.api.Proxy
import io.xbot.tdlib.api.ProxyTypeMtproto
import io.xbot.tdlib.api.ProxyTypeSocks5
import io.xbot.tdlib.api.SetTdlibParameters
import kotlinx.coroutines.withTimeoutOrNull
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class ManagedProxySettingsTest {
    private val root = Files.createTempDirectory("kotogram-proxy").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun anInstanceKeepsOnlyTheActiveProxy() = runTelegram(tdLib, root) {
        val client = clientOf(signIn(userId = 1).id)
        val proxies = koin.get<ProxyRepository>()

        proxies.updateProxySettings { ProxySettings(enabled = true, servers = [first, second], activeServer = first) }
        awaitCondition { enabledProxies(client) == [first] }

        proxies.updateProxySettings { it.copy(activeServer = second) }
        awaitCondition { enabledProxies(client) == [second] && tdLib.proxiesOf(client).size == 1 }

        proxies.updateProxySettings { it.copy(enabled = false) }
        awaitCondition { tdLib.proxiesOf(client).isEmpty() }
    }

    @Test
    fun aProxyTdlibRefusesLeavesTheEnabledOneOn() = runTelegram(tdLib, root) {
        val client = clientOf(signIn(userId = 1).id)
        val proxies = koin.get<ProxyRepository>()
        proxies.updateProxySettings { ProxySettings(enabled = true, servers = [first, refused], activeServer = first) }
        awaitCondition { enabledProxies(client) == [first] }

        proxies.updateProxySettings { it.copy(activeServer = refused) }
        awaitCondition { tdLib.requestsOf(client).any { it is AddProxy && it.proxy == refused } }

        assertNull(withTimeoutOrNull(1.seconds) { awaitCondition { enabledProxies(client) != [first] } })
    }

    @Test
    fun aNewInstanceGetsTheProxyBeforeItsParameters() = runTelegram(tdLib, root) {
        val account = clientOf(signIn(userId = 1).id)
        koin.get<ProxyRepository>().updateProxySettings {
            ProxySettings(enabled = true, servers = [first], activeServer = first)
        }
        awaitCondition { enabledProxies(account) == [first] }

        context.beginNewAuth()
        val requests = tdLib.requestsOf(clientOf(awaitAuth().id))

        val proxy = requests.indexOfFirst { it is AddProxy && it.proxy == first && it.enable }
        assertTrue(proxy in 0..<requests.indexOfFirst { it is SetTdlibParameters })
    }

    private fun enabledProxies(client: Int): List<Proxy> = tdLib.proxiesOf(client).filter {
        it.isEnabled
    }.map { it.proxy }

    private companion object {
        val first = Proxy(server = "first.example", port = 1080, type = ProxyTypeSocks5(username = "", password = ""))
        val second = Proxy(server = "second.example", port = 443, type = ProxyTypeMtproto(secret = "dd00"))
        val refused = Proxy(server = "refused.example", port = 0, type = ProxyTypeSocks5(username = "", password = ""))
    }
}
