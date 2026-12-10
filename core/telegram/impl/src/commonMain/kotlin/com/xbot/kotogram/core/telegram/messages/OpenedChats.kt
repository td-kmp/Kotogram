package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.CloseChat
import io.xbot.tdlib.api.OpenChat
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Adapted from TDLib's openChat docs: a chat stays open while anything that shows it runs.
@Inject
@SingleIn(AccountScope::class)
class OpenedChats(
    private val client: AccountClient,
) {
    private val mutex = Mutex()
    private val holders = HashMap<Long, Int>()

    suspend fun <T> whileOpen(
        chatId: Long,
        block: suspend () -> T,
    ): T {
        var isHeld = false
        try {
            mutex.withLock {
                val count = holders[chatId] ?: 0
                holders[chatId] = count + 1
                isHeld = true
                if (count == 0) client.request(OpenChat(chatId = chatId))
            }
            return block()
        } finally {
            if (isHeld) withContext(NonCancellable) { close(chatId) }
        }
    }

    private suspend fun close(chatId: Long) = mutex.withLock {
        val count = (holders[chatId] ?: 1) - 1
        if (count > 0) {
            holders[chatId] = count
        } else {
            holders.remove(chatId)
            client.request(CloseChat(chatId = chatId))
        }
    }
}
