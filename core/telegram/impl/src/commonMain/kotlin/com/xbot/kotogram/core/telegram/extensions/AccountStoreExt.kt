package com.xbot.kotogram.core.telegram.extensions

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.paging.CursorPagedContext
import com.xbot.kotogram.core.telegram.paging.LoadedItems
import com.xbot.kotogram.core.telegram.paging.PagedContextEvents
import com.xbot.kotogram.core.telegram.paging.PagedContextSpec
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal val AccountStore.me: MessageSender?
    get() = state.value.options.myUserId.takeIf { it != 0L }?.let { MessageSenderUser(userId = it) }

internal fun <T> AccountStore.view(read: (AccountState) -> T): Flow<T> =
    state.map(read).distinctUntilChanged { old, new -> old === new }

internal fun <T> AccountStore.stateView(
    scope: CoroutineScope,
    read: (AccountState) -> T,
): StateFlow<T> = view(read).stateIn(scope, SharingStarted.Eagerly, read(state.value))

// Workaround: TDLib answers some requests without an update, so what the store lacks is asked for before it is viewed.
internal fun <T : Any> AccountStore.askedView(
    read: (AccountState) -> T?,
    ask: suspend () -> Unit,
): Flow<T?> = flow {
    if (read(state.value) == null) ask()
    emitAll(view(read))
}

internal fun <T> AccountStore.refreshedView(
    read: (AccountState) -> T,
    refresh: suspend () -> Unit,
): Flow<T> = channelFlow {
    launch { refresh() }
    state.map(read).distinctUntilChanged().collect { send(it) }
}

internal fun <K : Any, T, P, ID : Any> AccountStore.pagedContext(
    scope: CoroutineScope,
    first: K,
    load: suspend (cursor: K, loaded: LoadedItems<T, P>) -> Either<TelegramError, P>,
    items: (P) -> List<T>,
    next: (page: P, loaded: LoadedItems<T, P>) -> K?,
    identity: (T) -> ID,
    totalCount: (P) -> Int? = { null },
    events: PagedContextEvents<T, P, ID>.() -> Unit = {},
): PagedContext<T, P> = CursorPagedContext(
    store = this,
    parent = scope,
    spec = PagedContextSpec(
        first = first,
        load = load,
        items = items,
        next = next,
        previous = { _, _ -> null },
        identity = identity,
        totalCount = totalCount,
        events = PagedContextEvents<T, P, ID>().apply(events),
    ),
)

// Adapted from TDLib's next_offset: the offset of the next page, and an empty one ends the list.
internal fun <T, P, ID : Any> AccountStore.offsetContext(
    scope: CoroutineScope,
    load: suspend (offset: String) -> Either<TelegramError, P>,
    items: (P) -> List<T>,
    nextOffset: (P) -> String,
    identity: (T) -> ID,
    totalCount: (P) -> Int? = { null },
    events: PagedContextEvents<T, P, ID>.() -> Unit = {},
): PagedContext<T, P> = pagedContext(
    scope = scope,
    first = "",
    load = { offset, _ -> load(offset) },
    items = items,
    next = { page, _ -> nextOffset(page).ifEmpty { null } },
    identity = identity,
    totalCount = totalCount,
    events = events,
)

// Adapted from TelegramCore's BlockedPeersContext: the next page is asked after the items loaded, until the total.
internal fun <T, P, ID : Any> AccountStore.listContext(
    scope: CoroutineScope,
    load: suspend (loaded: LoadedItems<T, P>) -> Either<TelegramError, P>,
    items: (P) -> List<T>,
    identity: (T) -> ID,
    totalCount: ((P) -> Int)? = null,
    events: PagedContextEvents<T, P, ID>.() -> Unit = {},
): PagedContext<T, P> = pagedContext(
    scope = scope,
    first = 0,
    load = { _, loaded -> load(loaded) },
    items = items,
    next = { page, loaded ->
        val total = totalCount?.invoke(page)
        loaded.count.takeIf { items(page).isNotEmpty() && (total == null || it < total) }
    },
    identity = identity,
    totalCount = { totalCount?.invoke(it) },
    events = events,
)
