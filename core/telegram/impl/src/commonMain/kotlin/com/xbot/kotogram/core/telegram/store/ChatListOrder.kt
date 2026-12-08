package com.xbot.kotogram.core.telegram.store

import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

// Adapted from TDLib's chatPosition docs: a list is its chats sorted by (order, chat id), both descending.
internal class ChatListOrder private constructor(
    private val orders: PersistentMap<Long, Long>,
    previous: SortedChats?,
    movedChatId: Long,
    movedFrom: Long,
) {
    constructor() : this(persistentMapOf(), previous = null, movedChatId = 0L, movedFrom = 0L)

    // Adapted from Telegram X's TdlibChatList: one chat moves in the order the last read built, else all are sorted.
    private val sorted = lazy {
        previous?.moving(movedChatId, movedFrom, orders[movedChatId] ?: 0L) ?: SortedChats.of(orders)
    }

    val chatIds: List<Long> get() = sorted.value.chatIds

    val size: Int get() = orders.size

    operator fun contains(chatId: Long): Boolean = chatId in orders

    fun placing(
        chatId: Long,
        order: Long,
    ): ChatListOrder {
        val old = orders[chatId] ?: 0L
        if (old == order) return this
        val changed = if (order != 0L) orders.putting(chatId, order) else orders.removing(chatId)
        val read = sorted.takeIf { it.isInitialized() }?.value
        return ChatListOrder(changed, read, chatId, old)
    }
}
