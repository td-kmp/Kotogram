package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.InputFile
import io.xbot.tdlib.api.MessageFileType

interface HistoryImportRepository {
    suspend fun getMessageFileType(messageFileHead: String): Either<TelegramError, MessageFileType>

    suspend fun getMessageImportConfirmationText(chatId: Long): Either<TelegramError, String>

    suspend fun importMessages(
        chatId: Long,
        messageFile: InputFile,
        attachedFiles: List<InputFile>,
    ): Either<TelegramError, Unit>
}
