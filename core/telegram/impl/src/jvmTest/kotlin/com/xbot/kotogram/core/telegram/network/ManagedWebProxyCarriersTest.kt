package com.xbot.kotogram.core.telegram.network

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import io.xbot.tdlib.api.ProcessWebProxyCarrierMessage
import io.xbot.tdlib.api.ReportWebProxyCarrierError
import io.xbot.tdlib.api.UpdateWebProxyCarrierClosed
import io.xbot.tdlib.api.UpdateWebProxyCarrierData
import io.xbot.tdlib.api.UpdateWebProxyCarrierOpened
import io.xbot.tdlib.api.WebProxyCarrier
import io.xbot.tdlib.api.WebProxyCarrierError
import io.xbot.tdlib.api.WebProxyCarrierErrorPaused
import io.xbot.tdlib.api.WebProxyCarrierErrorRefused
import io.xbot.tdlib.api.WebProxyCarrierErrorTerminated
import io.xbot.tdlib.api.WebProxyCarrierErrorUnsupported
import io.xbot.tdlib.api.WebProxyCarrierMessageBinary
import io.xbot.tdlib.api.WebProxyCarrierMessageText
import java.nio.file.Files
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ManagedWebProxyCarriersTest {
    private val root = Files.createTempDirectory("kotogram-carrier").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aCarrierForAPingIsRefused() = runTelegram(tdLib, root, webProxyCarrierHost = FakeHost()) {
        val client = clientOf(awaitAuth().id)

        tdLib.sendUpdate(client, UpdateWebProxyCarrierOpened(carrier(id = 1, isTemporary = true)))

        awaitCondition { errors(client) == [1 to WebProxyCarrierErrorRefused] }
    }

    @Test
    fun withoutAHostACarrierIsUnsupported() = runTelegram(tdLib, root) {
        val client = clientOf(awaitAuth().id)

        tdLib.sendUpdate(client, UpdateWebProxyCarrierOpened(carrier(id = 2)))

        awaitCondition { errors(client) == [2 to WebProxyCarrierErrorUnsupported] }
    }

    @Test
    fun aCarrierWaitsForTheForeground() = runTelegram(tdLib, root, webProxyCarrierHost = FakeHost()) {
        val client = clientOf(awaitAuth().id)
        val wakeupManager = koin.get<DefaultSharedWakeupManager>()
        foreground.value = false
        awaitCondition { !wakeupManager.inForeground.value }

        tdLib.sendUpdate(client, UpdateWebProxyCarrierOpened(carrier(id = 3)))

        awaitCondition { errors(client) == [3 to WebProxyCarrierErrorPaused] }
    }

    @Test
    fun aPageCarriesBothWaysInOrderUntilTdlibClosesIt() {
        val host = FakeHost()
        runTelegram(tdLib, root, webProxyCarrierHost = host) {
            val client = clientOf(awaitAuth().id)
            tdLib.sendUpdate(client, UpdateWebProxyCarrierOpened(carrier(id = 4)))
            awaitCondition { host.pages.isNotEmpty() }
            val page = host.pages.single()

            page.events.onMessage(WebProxyCarrierMessageText("""{"t":"tproxy-android-init"}"""))
            page.events.onMessage(WebProxyCarrierMessageBinary(byteArrayOf(1, 2)))
            page.events.onFailure(WebProxyCarrierErrorTerminated)
            tdLib.sendUpdate(client, UpdateWebProxyCarrierData(4, byteArrayOf(3)))
            tdLib.sendUpdate(client, UpdateWebProxyCarrierData(4, byteArrayOf(4, 5)))
            tdLib.sendUpdate(client, UpdateWebProxyCarrierClosed(4))

            awaitCondition { page.closed }
            assertEquals(2, page.delivered.size)
            assertContentEquals(byteArrayOf(3), page.delivered[0])
            assertContentEquals(byteArrayOf(4, 5), page.delivered[1])
            val messages = tdLib.requestsOf(client).filterIsInstance<ProcessWebProxyCarrierMessage>()
            assertEquals(2, messages.size)
            assertTrue(messages.all { it.carrierId == 4 })
            assertEquals(WebProxyCarrierMessageText("""{"t":"tproxy-android-init"}"""), messages[0].message)
            assertContentEquals(byteArrayOf(1, 2), (messages[1].message as WebProxyCarrierMessageBinary).data)
            assertEquals([4 to WebProxyCarrierErrorTerminated], errors(client))
        }
    }

    private fun errors(client: Int): List<Pair<Int, WebProxyCarrierError>> =
        tdLib.requestsOf(client).filterIsInstance<ReportWebProxyCarrierError>().map { it.carrierId to it.error }

    private fun carrier(
        id: Int,
        isTemporary: Boolean = false,
    ) = WebProxyCarrier(
        id = id,
        proxyId = 1,
        url = "https://relay.example/?bridge=capability#android=nonce",
        origin = "https://relay.example",
        pathPrefix = "/",
        bridgeObjectName = "TelegramWebProxy",
        isTemporary = isTemporary,
    )

    private class FakeHost : WebProxyCarrierHost {
        val pages = CopyOnWriteArrayList<FakePage>()

        override suspend fun isSupported(): Boolean = true

        override fun open(
            carrier: WebProxyCarrier,
            events: WebProxyCarrierEvents,
        ): WebProxyCarrierPage = FakePage(events).also { pages += it }
    }

    private class FakePage(
        val events: WebProxyCarrierEvents,
    ) : WebProxyCarrierPage {
        val delivered = CopyOnWriteArrayList<ByteArray>()

        @Volatile var closed = false

        override fun deliver(data: ByteArray) {
            delivered += data
        }

        override fun close() {
            closed = true
        }
    }
}
