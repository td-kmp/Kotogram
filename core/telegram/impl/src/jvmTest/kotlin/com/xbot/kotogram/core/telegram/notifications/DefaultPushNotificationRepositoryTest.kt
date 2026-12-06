package com.xbot.kotogram.core.telegram.notifications

import com.xbot.kotogram.core.telegram.account.Account
import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.TelegramTestRuntime
import com.xbot.kotogram.core.telegram.account.runTelegram
import io.xbot.tdlib.api.DeviceTokenFirebaseCloudMessaging
import io.xbot.tdlib.api.ProcessPushNotification
import kotlinx.coroutines.flow.flowOf
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultPushNotificationRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-push").toString()
    private val tdLib = FakeTdLib()
    private val token = DeviceTokenFirebaseCloudMessaging(token = "fcm", encrypt = true)

    @Test
    fun aPushGoesToTheAccountItWasSentTo() = runTelegram(tdLib, root, notificationToken = flowOf(token)) {
        val first = signIn(userId = 1)
        val second = signIn(userId = 2)
        awaitCondition { context.pushReceiverIds.value.size == 2 }
        tdLib.pushReceivers[PAYLOAD] = tdLib.pushReceiverOf(clientOf(second.id))

        koin.get<PushNotificationRepository>().processPushNotification(PAYLOAD)

        assertEquals(0, pushesOf(first))
        assertEquals(1, pushesOf(second))
    }

    @Test
    fun aPushForNoKnownReceiverGoesToEveryAccount() = runTelegram(tdLib, root) {
        val first = signIn(userId = 1)
        val second = signIn(userId = 2)

        koin.get<PushNotificationRepository>().processPushNotification(PAYLOAD)

        assertEquals(1, pushesOf(first))
        assertEquals(1, pushesOf(second))
    }

    private fun TelegramTestRuntime.pushesOf(account: Account): Int =
        tdLib.requestsOf(clientOf(account.id)).count { it == ProcessPushNotification(PAYLOAD) }

    private companion object {
        const val PAYLOAD = """{"p":"push"}"""
    }
}
