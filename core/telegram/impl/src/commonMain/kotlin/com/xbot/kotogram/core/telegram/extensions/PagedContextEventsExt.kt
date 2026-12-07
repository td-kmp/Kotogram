package com.xbot.kotogram.core.telegram.extensions

import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent
import com.xbot.kotogram.core.telegram.paging.ListChange
import com.xbot.kotogram.core.telegram.paging.PagedContextEvents
import io.xbot.tdlib.api.Update

internal fun <T, P, ID : Any> PagedContextEvents<T, P, ID>.onMessageChange(
    event: ListChange<T, P, ID>.(Update) -> CursorReactiveEvent<T, ID>?,
) {
    for (type in MESSAGE_CHANGES) on(type) { action -> event(action as Update) }
}
