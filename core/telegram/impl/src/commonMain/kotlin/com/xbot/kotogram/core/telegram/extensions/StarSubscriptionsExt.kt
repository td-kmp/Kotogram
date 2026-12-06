package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.StarSubscriptions

internal fun StarSubscriptions.appending(next: StarSubscriptions): StarSubscriptions {
    val known = subscriptions.mapTo(HashSet()) { it.id }
    return next.copy(subscriptions = subscriptions + next.subscriptions.filter { it.id !in known })
}
