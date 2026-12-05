package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.extensions.request
import io.xbot.tdlib.api.CloseChat
import io.xbot.tdlib.api.OpenChat
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Adapted from TDLib's openChat docs: a chat stays open while any of its windows is collected.
internal class OpenedChats(
    private val client: TdClient,
) {
    private val mutex = Mutex()
    private val windows = HashMap<Long, Int>()

    suspend fun open(chatId: Long) = mutex.withLock {
        val count = windows[chatId] ?: 0
        windows[chatId] = count + 1
        if (count == 0) client.request(OpenChat(chatId = chatId))
    }

    suspend fun close(chatId: Long) = mutex.withLock {
        val count = (windows[chatId] ?: 1) - 1
        if (count > 0) {
            windows[chatId] = count
        } else {
            windows.remove(chatId)
            client.request(CloseChat(chatId = chatId))
        }
    }
}
