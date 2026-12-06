package com.xbot.kotogram.core.telegram.network

import kotlin.time.Duration

// Adapted from TelegramCore's ProxyServerStatus.
sealed interface ProxyServerStatus {
    data object Checking : ProxyServerStatus

    data object NotAvailable : ProxyServerStatus

    data class Available(
        val roundTripTime: Duration,
    ) : ProxyServerStatus
}
