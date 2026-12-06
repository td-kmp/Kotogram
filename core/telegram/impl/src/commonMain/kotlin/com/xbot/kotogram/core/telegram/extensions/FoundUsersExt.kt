package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.FoundUsers

internal fun FoundUsers.appending(next: FoundUsers): FoundUsers {
    val known = userIds.toHashSet()
    return next.copy(userIds = userIds + next.userIds.filter { it !in known })
}
