package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update

// Adapted from Redux's combineReducers: a reducer of one part of the state, put back only when it changed.
internal abstract class SliceReducer<S>(
    private val slice: (AccountState) -> S,
    private val with: (AccountState, S) -> AccountState,
) : AccountReducer {
    abstract fun reduce(
        slice: S,
        update: Update,
    ): S

    final override fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        val old = slice(state)
        val new = reduce(old, update)
        return if (new === old) state else with(state, new)
    }
}
