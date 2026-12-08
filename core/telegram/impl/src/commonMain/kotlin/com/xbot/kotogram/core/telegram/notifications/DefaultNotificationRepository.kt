package com.xbot.kotogram.core.telegram.notifications

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.NotificationsState
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.RemoveNotification
import io.xbot.tdlib.api.RemoveNotificationGroup
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's AccountStateManager.notificationMessages, over TDLib's notification groups.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultNotificationRepository(
    store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : NotificationRepository {
    override val activeNotifications: StateFlow<ActiveNotifications> = store.state
        .map { it.notifications }
        .distinctUntilChanged { old, new ->
            old.groups === new.groups && old.restoredNotificationIds === new.restoredNotificationIds
        }
        .map(NotificationsState::toActiveNotifications)
        .stateIn(scope, SharingStarted.Eagerly, store.state.value.notifications.toActiveNotifications())

    override suspend fun removeNotification(
        notificationGroupId: Int,
        notificationId: Int,
    ): Either<TelegramError, Unit> = client.request(
        RemoveNotification(notificationGroupId = notificationGroupId, notificationId = notificationId),
    ).map { }

    override suspend fun removeNotificationGroup(
        notificationGroupId: Int,
        maxNotificationId: Int,
    ): Either<TelegramError, Unit> = client.request(
        RemoveNotificationGroup(notificationGroupId = notificationGroupId, maxNotificationId = maxNotificationId),
    ).map { }
}

private fun NotificationsState.toActiveNotifications() = ActiveNotifications(
    groups = groups.values.sortedBy { it.id },
    restoredNotificationIds = restoredNotificationIds,
)
