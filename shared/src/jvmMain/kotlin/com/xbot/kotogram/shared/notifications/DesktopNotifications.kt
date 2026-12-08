package com.xbot.kotogram.shared.notifications

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.account.Account
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.account.SharedAccountContext
import com.xbot.kotogram.core.telegram.notifications.InAppNotificationSettingsRepository
import com.xbot.kotogram.core.telegram.notifications.NotificationRepository
import com.xbot.kotogram.core.telegram.peers.PeerRepository
import dev.nucleusframework.notification.AuthorizationOption
import dev.nucleusframework.notification.NotificationCenter
import dev.nucleusframework.notification.common.DismissReason
import dev.nucleusframework.notification.common.NotificationHandle
import dev.nucleusframework.notification.common.NotificationManager
import dev.nucleusframework.notification.common.NotificationResult
import dev.nucleusframework.notification.common.notification
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.Notification
import io.xbot.tdlib.api.NotificationGroup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

// Adapted from Telegram for macOS's SharedNotificationManager: no notification for the account in view in front.
@Inject
@SingleIn(AppScope::class)
class DesktopNotifications(
    @ForScope(AppScope::class) private val appScope: CoroutineScope,
    private val context: SharedAccountContext,
    private val settings: InAppNotificationSettingsRepository,
    private val contents: NotificationContents,
    bindings: ApplicationBindings,
) {
    private val inForeground = bindings.applicationInForeground.stateIn(appScope, SharingStarted.Eagerly, false)
    private val shown = ConcurrentHashMap<NotificationKey, NotificationHandle>()
    private val seen = ConcurrentHashMap<AccountRecordId, MutableSet<Int>>()

    init {
        if (NotificationManager.isAvailable()) {
            NotificationCenter.requestAuthorization(AUTHORIZATION) { _, _ -> }
            appScope.launch { follow() }
        } else {
            Logger.i { "The system's notifications aren't available to this process" }
        }
    }

    private suspend fun follow() {
        combine(context.active, settings.inAppNotificationSettings) { active, settings ->
            NotifyingAccounts(
                accounts = if (settings.displayNotificationsFromAllAccounts) {
                    active.accounts
                } else {
                    listOfNotNull(active.primary)
                },
                isMultiAccount = active.accounts.size > 1,
            )
        }.distinctUntilChanged().collectLatest { notifying ->
            coroutineScope {
                for (account in notifying.accounts) launch { follow(account, notifying.isMultiAccount) }
            }
        }
    }

    private suspend fun follow(
        account: Account,
        isMultiAccount: Boolean,
    ) {
        val repository = account.graph.notifications
        val peers = account.graph.peers
        val accountName = if (isMultiAccount) peers.user(account.userId).first {
            it !is Loadable.Loading
        }.value?.let(contents::accountName) else null
        val seen = seen.getOrPut(account.id) { ConcurrentHashMap.newKeySet() }
        repository.activeNotifications.collect { active ->
            val entries = active.groups.flatMap { group -> group.notifications.map { NotificationEntry(group, it) } }
            val ids = entries.mapTo(HashSet()) { it.notification.id }
            shown.keys.filter { it.accountId == account.id && it.notificationId !in ids }
                .forEach { shown.remove(it)?.dismiss() }
            seen.retainAll(ids)
            for (entry in entries) {
                val id = entry.notification.id
                if (!seen.add(id) || id in active.restoredNotificationIds || isInView(account)) continue
                val content = contents.content(peers, account.userId, accountName, entry.group, entry.notification)
                if (content != null) show(account, repository, entry, content)
            }
        }
    }

    private fun isInView(account: Account): Boolean =
        inForeground.value && context.active.value.primary?.id == account.id

    private fun show(
        account: Account,
        repository: NotificationRepository,
        entry: NotificationEntry,
        content: NotificationContent,
    ) {
        val key = NotificationKey(account.id, entry.notification.id)
        val result = notification(
            title = content.title,
            message = content.body,
            onActivated = { appScope.launch { context.switchToAccount(account.id) } },
            onDismissed = { reason ->
                shown.remove(key)
                if (reason == DismissReason.USER_DISMISSED) {
                    appScope.launch { repository.removeNotification(entry.group.id, entry.notification.id) }
                }
            },
        ) {
            content.subtitle?.let { subtitle -> macos { this.subtitle = subtitle } }
        }.send()
        when (result) {
            is NotificationResult.Success -> shown[key] = result.handle
            is NotificationResult.Failure -> Logger.w { "A notification wasn't shown: ${result.reason}" }
        }
    }

    private companion object {
        val AUTHORIZATION = setOf(AuthorizationOption.ALERT, AuthorizationOption.SOUND, AuthorizationOption.BADGE)
    }
}

private data class NotifyingAccounts(
    val accounts: List<Account>,
    val isMultiAccount: Boolean,
)

private data class NotificationKey(
    val accountId: AccountRecordId,
    val notificationId: Int,
)

private class NotificationEntry(
    val group: NotificationGroup,
    val notification: Notification,
)
