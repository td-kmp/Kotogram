package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.GetMessageFileType
import io.xbot.tdlib.api.GetMessageImportConfirmationText
import io.xbot.tdlib.api.ImportMessages
import io.xbot.tdlib.api.InputFile
import io.xbot.tdlib.api.MessageFileType

// Adapted from TelegramCore's TelegramEngine.HistoryImport; TDLib uploads and imports in importMessages.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultHistoryImportRepository(
    private val client: AccountClient,
) : HistoryImportRepository {
    override suspend fun getMessageFileType(messageFileHead: String): Either<TelegramError, MessageFileType> =
        client.request(GetMessageFileType(messageFileHead = messageFileHead))

    override suspend fun getMessageImportConfirmationText(chatId: Long): Either<TelegramError, String> =
        client.request(GetMessageImportConfirmationText(chatId = chatId)).map { it.text }

    override suspend fun importMessages(
        chatId: Long,
        messageFile: InputFile,
        attachedFiles: List<InputFile>,
    ): Either<TelegramError, Unit> = client.request(
        ImportMessages(chatId = chatId, messageFile = messageFile, attachedFiles = attachedFiles),
    ).map { }
}
