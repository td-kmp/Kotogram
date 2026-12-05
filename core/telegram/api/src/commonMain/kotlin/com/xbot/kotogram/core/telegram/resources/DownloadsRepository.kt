package com.xbot.kotogram.core.telegram.resources

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.DownloadedFileCounts
import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.FoundFileDownloads
import io.xbot.tdlib.api.UpdateFileDownloads
import kotlinx.coroutines.flow.StateFlow

interface DownloadsRepository {
    val totals: StateFlow<UpdateFileDownloads?>

    val counts: StateFlow<DownloadedFileCounts?>

    suspend fun addFileToDownloads(
        fileId: Int,
        chatId: Long,
        messageId: Long,
        priority: FilePriority = FilePriority.UserRequestDownload,
    ): Either<TelegramError, File>

    suspend fun toggleDownloadIsPaused(
        fileId: Int,
        isPaused: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun toggleAllDownloadsArePaused(arePaused: Boolean): Either<TelegramError, Unit>

    suspend fun removeFileFromDownloads(
        fileId: Int,
        deleteFromCache: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun removeAllFilesFromDownloads(
        onlyActive: Boolean,
        onlyCompleted: Boolean,
        deleteFromCache: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun searchFileDownloads(
        query: String,
        onlyActive: Boolean,
        onlyCompleted: Boolean,
        offset: String,
        limit: Int,
    ): Either<TelegramError, FoundFileDownloads>
}
