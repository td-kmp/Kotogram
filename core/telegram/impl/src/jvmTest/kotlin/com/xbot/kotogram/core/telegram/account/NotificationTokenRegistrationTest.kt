package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.notifications.InAppNotificationSettingsRepository
import io.xbot.tdlib.api.DeviceTokenFirebaseCloudMessaging
import io.xbot.tdlib.api.RegisterDevice
import kotlinx.coroutines.flow.flowOf
import java.nio.file.Files
import kotlin.test.Test

class NotificationTokenRegistrationTest {
    private val root = Files.createTempDirectory("kotogram-tokens").toString()
    private val tdLib = FakeTdLib()
    private val token = DeviceTokenFirebaseCloudMessaging(token = "fcm", encrypt = true)

    @Test
    fun everyAccountRegistersWithTheOtherAccounts() = runTelegram(tdLib, root, notificationToken = flowOf(token)) {
        val first = signIn(userId = 1)
        val second = signIn(userId = 2)

        awaitCondition { lastRegistrationOf(first) == RegisterDevice(token, [2]) }
        awaitCondition { lastRegistrationOf(second) == RegisterDevice(token, [1]) }
        awaitCondition { registration.pushReceiverIds.value[second.id] == tdLib.pushReceiverOf(clientOf(second.id)) }
    }

    @Test
    fun withoutAllAccountsOnlyThePrimaryRegisters() = runTelegram(tdLib, root, notificationToken = flowOf(token)) {
        graph.inAppNotificationSettingsRepository.updateInAppNotificationSettings {
            it.copy(displayNotificationsFromAllAccounts = false)
        }
        val first = signIn(userId = 1)
        val second = signIn(userId = 2)
        awaitCondition { accounts.active.value.primary?.id == second.id }

        awaitCondition { lastRegistrationOf(second) == RegisterDevice(token, [1]) }
        awaitCondition { lastRegistrationOf(first) == RegisterDevice(token.copy(token = ""), [2]) }
        awaitCondition { first.id !in registration.pushReceiverIds.value }
    }

    private fun TelegramTestRuntime.lastRegistrationOf(account: Account): RegisterDevice? =
        tdLib.requestsOf(clientOf(account.id)).filterIsInstance<RegisterDevice>().lastOrNull()
}
