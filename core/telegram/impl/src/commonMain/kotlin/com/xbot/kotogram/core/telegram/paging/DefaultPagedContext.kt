package com.xbot.kotogram.core.telegram.paging

import arrow.core.Either
import arrow.core.right
import com.xbot.kotogram.core.telegram.LoadedList
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.store.AccountClient
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.ListSlot
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

// Adapted from TelegramCore's list contexts: TDLib's pages, kept in AccountState while someone views them.
internal class DefaultPagedContext<K, T, P>(
    private val store: AccountClient.Store,
    private val key: K,
    private val slots: (AccountState) -> PersistentMap<K, ListSlot<T, P>>,
    private val setSlots: AccountState.(PersistentMap<K, ListSlot<T, P>>) -> AccountState,
    private val pages: ListPages<T, P>,
    private val follow: (suspend DefaultPagedContext<K, T, P>.() -> Unit)? = null,
) : PagedContext<T, P> {
    override val list: Flow<LoadedList<T>> = viewing { it.list }

    override val firstPage: Flow<P?> = viewing { it.firstPage }

    override suspend fun loadMore(): Either<TelegramError, Unit> = load(isRefresh = false)

    override suspend fun refresh(): Either<TelegramError, Unit> = load(isRefresh = true)

    // Adapted from TelegramCore's StarsTransactionsContextImpl: the first page asked again, and what's new goes on top.
    suspend fun refreshHead() {
        val loaded = slots(store.state.value)[key]?.takeIf { it.firstPage != null } ?: return
        val page = pages.load(ListSlot()).getOrNull() ?: return
        change { slot -> if (slot?.generation == loaded.generation) slot.prepending(page) else slot }
    }

    private fun <R> viewing(read: (ListSlot<T, P>) -> R): Flow<R> = channelFlow {
        change { slot -> (slot ?: ListSlot()).let { it.copy(viewers = it.viewers + 1) } }
        try {
            follow?.let { follower -> launch { follower(this@DefaultPagedContext) } }
            store.view { slots(it)[key] }
                .filterNotNull()
                .onEach { if (it.needsFirstPage) launch { load(isRefresh = false) } }
                .map(read)
                .distinctUntilChanged { old, new -> old === new }
                .collect(::send)
        } finally {
            change { slot -> slot?.copy(viewers = slot.viewers - 1) }
        }
    }

    private suspend fun load(isRefresh: Boolean): Either<TelegramError, Unit> {
        val claimed = claim(isRefresh) ?: return Unit.right()
        var result: Either<TelegramError, P>? = null
        try {
            return pages.load(if (isRefresh) ListSlot() else claimed).also { result = it }.map { }
        } finally {
            change { slot ->
                val loaded = result
                when {
                    slot == null -> null

                    slot.generation != claimed.generation || loaded == null ->
                        slot.copy(list = slot.list.copy(isLoading = false))

                    else -> loaded.fold(
                        ifLeft = { slot.copy(list = slot.list.copy(isLoading = false, error = it)) },
                        ifRight = { slot.appending(it, isRefresh) },
                    )
                }
            }
        }
    }

    private fun claim(isRefresh: Boolean): ListSlot<T, P>? {
        var claimed: ListSlot<T, P>? = null
        change { slot ->
            claimed = slot
                ?.takeUnless { it.list.isLoading || (!isRefresh && it.list.isComplete) }
                ?.let { it.copy(list = it.list.copy(isLoading = true, error = null)) }
            claimed ?: slot
        }
        return claimed
    }

    private fun change(transform: (ListSlot<T, P>?) -> ListSlot<T, P>?) = store.update { state ->
        val all = slots(state)
        val slot = all[key]
        val changed = transform(slot)
        when {
            changed === slot -> state

            changed == null || (changed.viewers <= 0 && !changed.list.isLoading) ->
                if (slot == null) state else state.setSlots(all.removing(key))

            else -> state.setSlots(all.putting(key, changed))
        }
    }

    private val ListSlot<T, P>.needsFirstPage: Boolean
        get() = firstPage == null && list.items.isEmpty() && !list.isComplete && !list.isLoading && list.error == null

    // Adapted from TelegramCore's list contexts: an item a later page repeats is kept once.
    private fun ListSlot<T, P>.appending(
        page: P,
        isRefresh: Boolean,
    ): ListSlot<T, P> {
        val loaded = if (isRefresh) [] else list.items
        val known = loaded.mapTo(HashSet(), pages.identity)
        val items = loaded.toPersistentList().addingAll(pages.items(page).filter { known.add(pages.identity(it)) })
        return copy(
            list = LoadedList(
                items = items,
                totalCount = pages.totalCount(page) ?: list.totalCount.takeUnless { isRefresh },
                isComplete = pages.isComplete(page, items.size),
            ),
            firstPage = if (isRefresh || firstPage == null) page else firstPage,
            nextOffset = pages.nextOffset(page),
        )
    }

    private fun ListSlot<T, P>.prepending(page: P): ListSlot<T, P> {
        val known = list.items.mapTo(HashSet(), pages.identity)
        val fresh = pages.items(page).filterNot { pages.identity(it) in known }
        val items = list.items.toPersistentList().addingAllAt(0, fresh)
        return copy(list = list.copy(items = items, totalCount = list.totalCount?.plus(fresh.size)), firstPage = page)
    }
}
