package com.xbot.kotogram.core.telegram.extensions

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.paging.DefaultPagedContext
import com.xbot.kotogram.core.telegram.paging.ListPages
import com.xbot.kotogram.core.telegram.store.AccountClient
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.ListSlot
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderUser
import kotlinx.collections.immutable.PersistentMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal val AccountClient.Store.me: MessageSender?
    get() = state.value.options.myUserId.takeIf { it != 0L }?.let { MessageSenderUser(userId = it) }

internal fun <T> AccountClient.Store.view(read: (AccountState) -> T): Flow<T> =
    state.map(read).distinctUntilChanged { old, new -> old === new }

internal fun <T> AccountClient.Store.stateView(
    scope: CoroutineScope,
    read: (AccountState) -> T,
): StateFlow<T> = view(read).stateIn(scope, SharingStarted.Eagerly, read(state.value))

// Workaround: TDLib answers some requests without an update, so what the store lacks is asked for before it is viewed.
internal fun <T : Any> AccountClient.Store.cached(
    read: (AccountState) -> T?,
    asksAgain: Boolean = false,
    ask: suspend () -> Either<TelegramError, *>,
): Flow<Loadable<T>> = channelFlow {
    val failure = MutableStateFlow<Pair<TelegramError, T?>?>(null)
    val before = read(state.value)
    if (asksAgain || before == null) launch { ask().onLeft { failure.value = it to read(state.value) } }
    combine(view(read), failure) { value, failed ->
        when {
            failed != null && failed.second === value -> Loadable.Failed(failed.first, value)
            value != null -> Loadable.Loaded(value)
            else -> Loadable.Loading
        }
    }.collect(::send)
}

// Adapted from TDLib's next_offset: the offset of the next page, and an empty one ends the list.
internal fun <K, T, P> AccountClient.Store.offsetContext(
    key: K,
    slots: (AccountState) -> PersistentMap<K, ListSlot<T, P>>,
    setSlots: AccountState.(PersistentMap<K, ListSlot<T, P>>) -> AccountState,
    load: suspend (offset: String) -> Either<TelegramError, P>,
    items: (P) -> List<T>,
    nextOffset: (P) -> String,
    identity: (T) -> Any,
    totalCount: (P) -> Int? = { null },
    follow: (suspend DefaultPagedContext<K, T, P>.() -> Unit)? = null,
): PagedContext<T, P> = DefaultPagedContext(
    store = this,
    key = key,
    slots = slots,
    setSlots = setSlots,
    pages = ListPages(
        load = { load(it.nextOffset) },
        items = items,
        identity = identity,
        totalCount = totalCount,
        nextOffset = nextOffset,
        isComplete = { page, _ -> nextOffset(page).isEmpty() },
    ),
    follow = follow,
)

// Adapted from TelegramCore's BlockedPeersContext: the next page is asked after the items loaded, until the total.
internal fun <K, T, P> AccountClient.Store.listContext(
    key: K,
    slots: (AccountState) -> PersistentMap<K, ListSlot<T, P>>,
    setSlots: AccountState.(PersistentMap<K, ListSlot<T, P>>) -> AccountState,
    load: suspend (loaded: ListSlot<T, P>) -> Either<TelegramError, P>,
    items: (P) -> List<T>,
    identity: (T) -> Any,
    totalCount: ((P) -> Int)? = null,
): PagedContext<T, P> = DefaultPagedContext(
    store = this,
    key = key,
    slots = slots,
    setSlots = setSlots,
    pages = ListPages(
        load = load,
        items = items,
        identity = identity,
        totalCount = { totalCount?.invoke(it) },
        nextOffset = { "" },
        isComplete = { page, count -> items(page).isEmpty() || totalCount?.invoke(page)?.let { count >= it } == true },
    ),
)
