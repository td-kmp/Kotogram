package com.xbot.kotogram.core.telegram.network

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.network.ProxyServerStatus.Available
import com.xbot.kotogram.core.telegram.network.ProxyServerStatus.Checking
import com.xbot.kotogram.core.telegram.network.ProxyServerStatus.NotAvailable
import io.xbot.tdlib.api.Proxy
import io.xbot.tdlib.api.ProxyTypeSocks5
import io.xbot.tdlib.api.ProxyTypeWeb
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class DefaultProxyRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-proxy-settings").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theStoredSettingsReadBackWhole() = runTelegram(tdLib, root) {
        val settings = ProxySettings(enabled = true, servers = [reachable, web], activeServer = web, useForCalls = true)
        val repository = koin.get<ProxyRepository>()

        repository.updateProxySettings { settings }

        assertEquals(settings, repository.proxySettings.first { it == settings })
    }

    @Test
    fun everyServerButAWebOneIsPingedOnce() = runTelegram(tdLib, root) {
        awaitAuth()

        val statuses = koin.get<ProxyRepository>()
            .serverStatuses(flowOf([reachable, unreachable, web]))
            .first { statuses -> Checking !in statuses.values }

        assertEquals(
            mapOf(reachable to Available(FakeTdLib.PING.seconds), unreachable to NotAvailable),
            statuses,
        )
    }

    private companion object {
        val reachable =
            Proxy(server = "reachable.example", port = 1080, type = ProxyTypeSocks5(username = "", password = ""))
        val unreachable =
            Proxy(server = FakeTdLib.UNREACHABLE, port = 1080, type = ProxyTypeSocks5(username = "", password = ""))
        val web = Proxy(server = "web.example", port = 443, type = ProxyTypeWeb(path = "relay", secret = "00"))
    }
}
