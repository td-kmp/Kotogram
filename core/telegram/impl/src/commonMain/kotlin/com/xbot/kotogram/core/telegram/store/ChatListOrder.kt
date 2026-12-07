package com.xbot.kotogram.core.telegram.store

import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

// Adapted from TDLib's chatPosition docs: a list is its chats sorted by (order, chat id), both descending.
internal class ChatListOrder(
    private val orders: PersistentMap<Long, Long> = persistentMapOf(),
) {
    val chatIds: List<Long> by lazy {
        orders.entries.sortedWith(compareByDescending<Map.Entry<Long, Long>> { it.value }.thenByDescending { it.key })
            .map { it.key }
    }

    val size: Int get() = orders.size

    operator fun contains(chatId: Long): Boolean = chatId in orders

    fun placing(
        chatId: Long,
        order: Long,
    ): ChatListOrder = when {
        order != 0L -> ChatListOrder(orders.putting(chatId, order))
        chatId in orders -> ChatListOrder(orders.removing(chatId))
        else -> this
    }
}
