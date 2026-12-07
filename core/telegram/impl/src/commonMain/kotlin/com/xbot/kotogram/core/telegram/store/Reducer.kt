package com.xbot.kotogram.core.telegram.store

import kotlin.reflect.KClass

// Adapted from Redux Toolkit's createReducer: a reducer is the cases it handles, each picked by the action's type.
internal class Reducer<S>(
    private val slice: (AccountState) -> S,
    private val with: AccountState.(S) -> AccountState,
    cases: Map<KClass<*>, S.(Any) -> S>,
) {
    val routes: Map<KClass<*>, (AccountState, Any) -> AccountState> = cases.mapValues { entry ->
        { state, action -> reduce(state, entry.value, action) }
    }

    private fun reduce(
        state: AccountState,
        case: S.(Any) -> S,
        action: Any,
    ): AccountState {
        val old = slice(state)
        val new = old.case(action)
        return if (new === old) state else state.with(new)
    }
}

internal inline fun <S> reducer(
    noinline slice: (AccountState) -> S,
    noinline with: AccountState.(S) -> AccountState,
    cases: ReducerBuilder<S>.() -> Unit,
): Reducer<S> = Reducer(slice, with, ReducerBuilder<S>().apply(cases).cases)

internal inline fun accountReducer(cases: ReducerBuilder<AccountState>.() -> Unit): Reducer<AccountState> =
    reducer({ it }, { it }, cases)
