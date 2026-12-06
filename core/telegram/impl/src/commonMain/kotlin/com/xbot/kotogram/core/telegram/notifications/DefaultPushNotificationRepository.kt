package com.xbot.kotogram.core.telegram.notifications

import arrow.core.Either
import arrow.core.right
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.Account
import com.xbot.kotogram.core.telegram.account.SharedAccountContext
import com.xbot.kotogram.core.telegram.extensions.executeRequest
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.GetCountryCode
import io.xbot.tdlib.api.GetPushReceiverId
import io.xbot.tdlib.api.ProcessPushNotification
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

// Adapted from Telegram X's PushProcessor: the receiver's account, or every account when none is known.
internal class DefaultPushNotificationRepository(
    private val context: SharedAccountContext,
) : PushNotificationRepository {
    override suspend fun processPushNotification(payload: String): Either<TelegramError, Unit> {
        val accounts = withTimeoutOrNull(ACCOUNTS_TIMEOUT) {
            context.active.first { it.accounts.isNotEmpty() }
        }?.accounts ?: return Unit.right()
        val receiverId = accounts.first().instance.client.executeRequest(GetPushReceiverId(payload)).getOrNull()?.id
        val receivers = context.pushReceiverIds.value
        val targets = accounts.filter { receiverId != null && receivers[it.id] == receiverId }.ifEmpty { accounts }
        val results = coroutineScope { targets.map { async { process(it, payload) } }.awaitAll() }
        return results.firstOrNull { it.isRight() } ?: results.first()
    }

    // Adapted from Telegram X's Tdlib.processPushOrSync: a push TDLib can't show alone is fetched over the network.
    private suspend fun process(
        account: Account,
        payload: String,
    ): Either<TelegramError, Unit> {
        val client = account.instance.client
        val result = client.request(ProcessPushNotification(payload = payload)).map { }
        val synced = result.leftOrNull()?.let {
            it != TelegramError.Unauthorized &&
                client.request(GetCountryCode).isRight()
        }
        account.koinScope.get<AccountStore>().state.first { !it.notifications.havePendingNotifications }
        return if (synced == true) Unit.right() else result
    }

    private companion object {
        val ACCOUNTS_TIMEOUT = 10.seconds
    }
}
