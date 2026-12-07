package com.xbot.kotogram.core.telegram.calls

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.FoundMessages
import io.xbot.tdlib.api.Message

interface CallListRepository {
    fun callMessagesContext(onlyMissed: Boolean): PagedContext<Message, FoundMessages>

    suspend fun deleteAllCallMessages(revoke: Boolean): Either<TelegramError, Unit>
}
