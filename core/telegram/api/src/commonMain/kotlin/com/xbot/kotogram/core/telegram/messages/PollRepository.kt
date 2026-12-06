package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.InputChecklistTask
import io.xbot.tdlib.api.InputPollOption
import io.xbot.tdlib.api.PollVoters

interface PollRepository {
    suspend fun setPollAnswer(
        chatId: Long,
        messageId: Long,
        optionIds: List<Int>,
    ): Either<TelegramError, Unit>

    suspend fun stopPoll(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, Unit>

    suspend fun addPollOption(
        chatId: Long,
        messageId: Long,
        option: InputPollOption,
    ): Either<TelegramError, Unit>

    suspend fun deletePollOption(
        chatId: Long,
        messageId: Long,
        optionId: String,
    ): Either<TelegramError, Unit>

    suspend fun getPollVoters(
        chatId: Long,
        messageId: Long,
        optionId: Int,
        offset: Int,
        limit: Int,
    ): Either<TelegramError, PollVoters>

    suspend fun addChecklistTasks(
        chatId: Long,
        messageId: Long,
        tasks: List<InputChecklistTask>,
    ): Either<TelegramError, Unit>

    suspend fun markChecklistTasksAsDone(
        chatId: Long,
        messageId: Long,
        markedAsDoneTaskIds: List<Int>,
        markedAsNotDoneTaskIds: List<Int>,
    ): Either<TelegramError, Unit>
}
