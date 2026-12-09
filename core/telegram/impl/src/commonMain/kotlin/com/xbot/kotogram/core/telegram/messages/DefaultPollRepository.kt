package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AddChecklistTasks
import io.xbot.tdlib.api.AddPollOption
import io.xbot.tdlib.api.DeletePollOption
import io.xbot.tdlib.api.GetPollVoters
import io.xbot.tdlib.api.InputChecklistTask
import io.xbot.tdlib.api.InputPollOption
import io.xbot.tdlib.api.MarkChecklistTasksAsDone
import io.xbot.tdlib.api.PollVoters
import io.xbot.tdlib.api.SetPollAnswer
import io.xbot.tdlib.api.StopPoll

// Adapted from TelegramCore's poll and to-do requests in TelegramEngine.Messages.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultPollRepository(
    private val client: AccountClient,
) : PollRepository {
    override suspend fun setPollAnswer(
        chatId: Long,
        messageId: Long,
        optionIds: List<Int>,
    ): Either<TelegramError, Unit> =
        client.request(SetPollAnswer(chatId = chatId, messageId = messageId, optionIds = optionIds)).map { }

    override suspend fun stopPoll(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, Unit> = client.request(StopPoll(chatId = chatId, messageId = messageId)).map { }

    override suspend fun addPollOption(
        chatId: Long,
        messageId: Long,
        option: InputPollOption,
    ): Either<TelegramError, Unit> =
        client.request(AddPollOption(chatId = chatId, messageId = messageId, option = option)).map { }

    override suspend fun deletePollOption(
        chatId: Long,
        messageId: Long,
        optionId: String,
    ): Either<TelegramError, Unit> =
        client.request(DeletePollOption(chatId = chatId, messageId = messageId, optionId = optionId)).map { }

    override suspend fun getPollVoters(
        chatId: Long,
        messageId: Long,
        optionId: Int,
        offset: Int,
        limit: Int,
    ): Either<TelegramError, PollVoters> = client.request(
        GetPollVoters(chatId = chatId, messageId = messageId, optionId = optionId, offset = offset, limit = limit),
    )

    override suspend fun addChecklistTasks(
        chatId: Long,
        messageId: Long,
        tasks: List<InputChecklistTask>,
    ): Either<TelegramError, Unit> =
        client.request(AddChecklistTasks(chatId = chatId, messageId = messageId, tasks = tasks)).map { }

    override suspend fun markChecklistTasksAsDone(
        chatId: Long,
        messageId: Long,
        markedAsDoneTaskIds: List<Int>,
        markedAsNotDoneTaskIds: List<Int>,
    ): Either<TelegramError, Unit> = client.request(
        MarkChecklistTasksAsDone(
            chatId = chatId,
            messageId = messageId,
            markedAsDoneTaskIds = markedAsDoneTaskIds,
            markedAsNotDoneTaskIds = markedAsNotDoneTaskIds,
        ),
    ).map { }
}
