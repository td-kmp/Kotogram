package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.UpdateCall

internal val CallsReducer = reducer(AccountState::calls, { copy(calls = it) }) {
    on<UpdateCall> { copy(calls = calls.putting(it.call.id, it.call)) }
}
