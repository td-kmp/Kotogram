package com.xbot.kotogram.core.telegram.notifications

import arrow.core.Either
import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.Account
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.account.ActiveAccounts
import com.xbot.kotogram.core.telegram.account.SharedAccountContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.withoutToken
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.DeviceToken
import io.xbot.tdlib.api.RegisterDevice
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

@Inject
@SingleIn(AppScope::class)
class DeviceTokenRegistration(
    @ForScope(AppScope::class) private val appScope: CoroutineScope,
    private val accounts: SharedAccountContext,
    private val bindings: ApplicationBindings,
    private val inAppNotificationSettings: InAppNotificationSettingsRepository,
) {
    internal val pushReceiverIds: StateFlow<PersistentMap<AccountRecordId, Long>>
        field = MutableStateFlow(persistentMapOf())

    fun start() {
        appScope.launch { updateNotificationTokensRegistration() }
    }

    // Adapted from TelegramUI's SharedAccountContextImpl.updateNotificationTokensRegistration.
    private suspend fun updateNotificationTokensRegistration() {
        combine(
            bindings.notificationToken.distinctUntilChanged(),
            accounts.active,
            inAppNotificationSettings.inAppNotificationSettings,
            ::NotificationTokenState,
        ).collectLatest { (token, accounts, settings) ->
            pushReceiverIds.update { ids ->
                ids.filterKeys { id -> accounts.accounts.any { it.id == id } }.toPersistentMap()
            }
            if (token == null) return@collectLatest
            val notifying = if (settings.displayNotificationsFromAllAccounts) {
                accounts.accounts
            } else {
                listOfNotNull(accounts.primary)
            }
            coroutineScope {
                for (account in accounts.accounts) {
                    val otherUserIds = accounts.accounts.map(Account::userId) - account.userId
                    val deviceToken = if (account in notifying) token else token.withoutToken()
                    launch { registerDevice(account, deviceToken, otherUserIds) }
                }
            }
        }
    }

    // Adapted from Telegram X's Tdlib.checkDeviceTokenImpl: TDLib doesn't retry a registration, so it is tried again.
    private suspend fun registerDevice(
        account: Account,
        deviceToken: DeviceToken,
        otherUserIds: List<Long>,
    ) {
        while (true) {
            when (val result = account.graph.client.request(RegisterDevice(deviceToken, otherUserIds))) {
                is Either.Right -> {
                    val receiverId = result.value.id
                    pushReceiverIds.update {
                        if (receiverId == 0L) it.removing(account.id) else it.putting(account.id, receiverId)
                    }
                    return
                }

                is Either.Left -> {
                    Logger.w { "The device wasn't registered for account ${account.id.value}: ${result.value}" }
                    val floodWait = (result.value as? TelegramError.TooManyRequests)?.retryAfter ?: REGISTER_RETRY
                    delay(maxOf(floodWait, REGISTER_RETRY))
                }
            }
        }
    }

    private companion object {
        // Copied from Telegram X's Tdlib.checkDeviceTokenImpl: a failed registration waits at least 5 s.
        val REGISTER_RETRY = 5.seconds
    }
}

private data class NotificationTokenState(
    val token: DeviceToken?,
    val accounts: ActiveAccounts,
    val settings: InAppNotificationSettings,
)
