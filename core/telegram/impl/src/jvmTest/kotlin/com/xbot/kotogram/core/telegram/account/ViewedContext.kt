package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.LoadedList
import com.xbot.kotogram.core.telegram.PagedContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

internal class ViewedContext<T, P>(
    private val context: PagedContext<T, P>,
    parent: CoroutineScope,
) : AutoCloseable {
    private val viewer = CoroutineScope(parent.coroutineContext + Job(parent.coroutineContext[Job]))

    val state: StateFlow<LoadedList<T>> = context.list.stateIn(viewer, SharingStarted.Eagerly, LoadedList())

    val firstPage: StateFlow<P?> = context.firstPage.stateIn(viewer, SharingStarted.Eagerly, null)

    val totalCount: Int? get() = state.value.totalCount

    suspend fun loadMore() = context.loadMore()

    suspend fun refresh() = context.refresh()

    override fun close() = viewer.coroutineContext[Job]!!.cancel()
}

internal val LoadedList<*>.isLoaded: Boolean
    get() = !isLoading && (items.isNotEmpty() || isComplete)
