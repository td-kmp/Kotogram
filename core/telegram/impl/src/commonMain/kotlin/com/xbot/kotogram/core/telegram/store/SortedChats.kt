package com.xbot.kotogram.core.telegram.store

internal class SortedChats(
    private val ids: LongArray,
    private val orders: LongArray,
) {
    val chatIds: List<Long> = ids.asList()

    fun moving(
        chatId: Long,
        from: Long,
        to: Long,
    ): SortedChats {
        val removed = if (from == 0L) -1 else indexOf(chatId, from)
        val inserted = if (to == 0L) -1 else insertionOf(chatId, to)
        val size = ids.size - (if (removed >= 0) 1 else 0) + (if (inserted >= 0) 1 else 0)
        val movedIds = LongArray(size)
        val movedOrders = LongArray(size)
        var at = 0
        for (index in 0..ids.size) {
            if (index == inserted) {
                movedIds[at] = chatId
                movedOrders[at++] = to
            }
            if (index == ids.size || index == removed) continue
            movedIds[at] = ids[index]
            movedOrders[at++] = orders[index]
        }
        return SortedChats(movedIds, movedOrders)
    }

    private fun indexOf(
        chatId: Long,
        order: Long,
    ): Int {
        val at = insertionOf(chatId, order)
        return if (at < ids.size && ids[at] == chatId && orders[at] == order) at else -1
    }

    private fun insertionOf(
        chatId: Long,
        order: Long,
    ): Int {
        var low = 0
        var high = ids.size
        while (low < high) {
            val middle = (low + high) ushr 1
            val precedes = order > orders[middle] || (order == orders[middle] && chatId >= ids[middle])
            if (precedes) high = middle else low = middle + 1
        }
        return low
    }

    companion object {
        fun of(orders: Map<Long, Long>): SortedChats {
            val sorted = orders.entries.sortedWith(
                compareByDescending<Map.Entry<Long, Long>> { it.value }.thenByDescending { it.key },
            )
            return SortedChats(LongArray(sorted.size) { sorted[it].key }, LongArray(sorted.size) { sorted[it].value })
        }
    }
}
