package com.xbot.kotogram.core.telegram.store

import kotlin.reflect.KClass

// Adapted from Redux Toolkit's builder.addCase and addMatcher: cases by type, and cases of one type run in their order.
internal class ReducerBuilder<S> {
    @PublishedApi
    internal val cases: MutableMap<KClass<*>, S.(Any) -> S> = LinkedHashMap()

    inline fun <reified A : Any> on(noinline reduce: S.(A) -> S) = on(A::class) { action -> reduce(action as A) }

    fun on(
        type: KClass<*>,
        reduce: S.(Any) -> S,
    ) {
        val earlier = cases[type]
        cases[type] = if (earlier == null) reduce else { action -> reduce(earlier(this, action), action) }
    }
}
