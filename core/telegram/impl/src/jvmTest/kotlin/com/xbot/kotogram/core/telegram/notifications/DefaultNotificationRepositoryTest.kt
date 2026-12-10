package com.xbot.kotogram.core.telegram.notifications

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.Notification
import io.xbot.tdlib.api.NotificationGroup
import io.xbot.tdlib.api.NotificationGroupTypeMessages
import io.xbot.tdlib.api.NotificationTypeNewSecretChat
import io.xbot.tdlib.api.OptionValueInteger
import io.xbot.tdlib.api.RemoveNotification
import io.xbot.tdlib.api.SetOption
import io.xbot.tdlib.api.UpdateActiveNotifications
import io.xbot.tdlib.api.UpdateNotificationGroup
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DefaultNotificationRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-notifications").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun tdlibsNotificationApiIsTurnedOn() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)

        awaitCondition {
            tdLib.requestsOf(client).any {
                it is SetOption && it.name == "notification_group_count_max" &&
                    (it.value as? OptionValueInteger)?.value == 25L
            }
        }
    }

    @Test
    fun theGroupsFollowTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val notifications = account.test.notificationRepository.activeNotifications

        tdLib.sendUpdate(client, UpdateActiveNotifications(groups = [group(notification(id = 10))]))
        val restored = notifications.first { it.groups.isNotEmpty() }
        assertEquals(setOf(10), restored.restoredNotificationIds)

        tdLib.sendUpdate(client, groupUpdate(added = [notification(id = 11)], removed = [10]))
        val updated = notifications.first { active ->
            active.groups.singleOrNull()?.notifications?.map { it.id } == listOf(11)
        }
        assertTrue(updated.restoredNotificationIds.isEmpty())

        tdLib.sendUpdate(client, groupUpdate(added = [], removed = [11]))
        notifications.first { it.groups.isEmpty() }
    }

    @Test
    fun aDismissedNotificationIsRemovedInTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)

        account.test.notificationRepository.removeNotification(notificationGroupId = 1, notificationId = 11)

        assertTrue(RemoveNotification(notificationGroupId = 1, notificationId = 11) in tdLib.requestsOf(client))
    }

    private fun group(vararg notifications: Notification) = NotificationGroup(
        id = GROUP,
        type = NotificationGroupTypeMessages,
        chatId = CHAT,
        totalCount = notifications.size,
        notifications = notifications.toList(),
    )

    private fun groupUpdate(
        added: List<Notification>,
        removed: List<Int>,
    ) = UpdateNotificationGroup(
        notificationGroupId = GROUP,
        type = NotificationGroupTypeMessages,
        chatId = CHAT,
        notificationSettingsChatId = CHAT,
        totalCount = added.size,
        addedNotifications = added,
        removedNotificationIds = removed,
    )

    private fun notification(id: Int) = Notification(id = id, date = 1, type = NotificationTypeNewSecretChat)

    private companion object {
        const val GROUP = 1
        const val CHAT = 42L
    }
}
