package com.xbot.kotogram.core.telegram.store

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class ChatListOrderTest {
    @Test
    fun theOrderMatchesASortWhateverTheReadsBetweenChanges() {
        val random = Random(SEED)
        val expected = HashMap<Long, Long>()
        var order = ChatListOrder()
        repeat(CHANGES) {
            val chatId = random.nextLong(1, CHATS)
            val position = if (random.nextInt(LEAVES) == 0) 0L else random.nextLong(1, ORDERS)
            order = order.placing(chatId, position)
            if (position == 0L) expected.remove(chatId) else expected[chatId] = position
            if (random.nextBoolean()) {
                val sorted = expected.entries.sortedWith(
                    compareByDescending<Map.Entry<Long, Long>> { it.value }.thenByDescending { it.key },
                )
                assertEquals(sorted.map { it.key }, order.chatIds)
            }
        }
    }

    private companion object {
        const val SEED = 13
        const val CHANGES = 5_000
        const val CHATS = 300L
        const val ORDERS = 50L
        const val LEAVES = 10
    }
}
