package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.store.ReducerBuilder
import io.xbot.tdlib.api.Update

internal fun <S> ReducerBuilder<S>.onMessageChange(reduce: S.(Update) -> S) {
    for (type in MESSAGE_CHANGES) on(type) { action -> reduce(action as Update) }
}
