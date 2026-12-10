package com.xbot.kotogram.core.telegram.resources

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AddFileToDownloads
import io.xbot.tdlib.api.DownloadedFileCounts
import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.FoundFileDownloads
import io.xbot.tdlib.api.RemoveAllFilesFromDownloads
import io.xbot.tdlib.api.RemoveFileFromDownloads
import io.xbot.tdlib.api.SearchFileDownloads
import io.xbot.tdlib.api.ToggleAllDownloadsArePaused
import io.xbot.tdlib.api.ToggleDownloadIsPaused
import io.xbot.tdlib.api.UpdateFileDownloads
import kotlinx.coroutines.flow.StateFlow

// Adapted from TelegramUI's FetchManager interactive fetches and TelegramCore's RecentDownloadItem, over TDLib's manager.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultDownloadsRepository(
    private val client: AccountClient,
    downloads: FileDownloads,
) : DownloadsRepository {
    override val totals: StateFlow<UpdateFileDownloads?> = downloads.totals

    override val counts: StateFlow<DownloadedFileCounts?> = downloads.counts

    override suspend fun addFileToDownloads(
        fileId: Int,
        chatId: Long,
        messageId: Long,
        priority: FilePriority,
    ): Either<TelegramError, File> = client.request(
        AddFileToDownloads(fileId = fileId, chatId = chatId, messageId = messageId, priority = priority.value),
    )

    override suspend fun toggleDownloadIsPaused(
        fileId: Int,
        isPaused: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(ToggleDownloadIsPaused(fileId = fileId, isPaused = isPaused)).map { }

    override suspend fun toggleAllDownloadsArePaused(arePaused: Boolean): Either<TelegramError, Unit> =
        client.request(ToggleAllDownloadsArePaused(arePaused = arePaused)).map { }

    override suspend fun removeFileFromDownloads(
        fileId: Int,
        deleteFromCache: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(RemoveFileFromDownloads(fileId = fileId, deleteFromCache = deleteFromCache)).map { }

    override suspend fun removeAllFilesFromDownloads(
        onlyActive: Boolean,
        onlyCompleted: Boolean,
        deleteFromCache: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        RemoveAllFilesFromDownloads(
            onlyActive = onlyActive,
            onlyCompleted = onlyCompleted,
            deleteFromCache = deleteFromCache,
        ),
    ).map { }

    override suspend fun searchFileDownloads(
        query: String,
        onlyActive: Boolean,
        onlyCompleted: Boolean,
        offset: String,
        limit: Int,
    ): Either<TelegramError, FoundFileDownloads> = client.request(
        SearchFileDownloads(
            query = query,
            onlyActive = onlyActive,
            onlyCompleted = onlyCompleted,
            offset = offset,
            limit = limit,
        ),
    )
}
