package com.xbot.kotogram.core.telegram.resources

import arrow.core.Either
import arrow.core.left
import arrow.core.raise.either
import arrow.core.raise.ensure
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.status
import com.xbot.kotogram.core.telegram.extensions.updatesOf
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ExposeImplBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.github.vinceglb.filekit.PlatformFile
import io.xbot.tdlib.api.CancelDownloadFile
import io.xbot.tdlib.api.CancelPreliminaryUploadFile
import io.xbot.tdlib.api.DownloadFile
import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.FileType
import io.xbot.tdlib.api.GetFile
import io.xbot.tdlib.api.GetFileDownloadedPrefixSize
import io.xbot.tdlib.api.GetStorageStatistics
import io.xbot.tdlib.api.InputFile
import io.xbot.tdlib.api.OptimizeStorage
import io.xbot.tdlib.api.PreliminaryUploadFile
import io.xbot.tdlib.api.ReadFilePart
import io.xbot.tdlib.api.StorageStatistics
import io.xbot.tdlib.api.UpdateFile
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Adapted from TelegramCore's TelegramEngine.Resources: fetches by priority, statuses, data and storage, over TDLib's files.
@Suppress("TooManyFunctions")
@Inject
@ExposeImplBinding
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
class DefaultFileRepository(
    private val client: AccountClient,
    private val downloads: FileDownloads,
    private val inputFiles: InputFiles,
) : FileRepository {
    private val waiters = Mutex()
    private val partLocks = Mutex()
    private val parts = HashMap<Int, Mutex>()
    private val waiting = HashMap<Int, Int>()

    // Adapted from Postbox's MediaBox.resourceStatus: the file as TDLib has it when asked, then its changes.
    override fun file(file: File): Flow<File> = channelFlow {
        send(file)
        val order = Mutex()
        var isUpdated = false
        // Workaround: updates have no replay, so the file's updates are followed before TDLib is asked for it.
        launch(start = CoroutineStart.UNDISPATCHED) {
            client.updatesOf<UpdateFile>().collect { update ->
                if (update.file.id == file.id) {
                    order.withLock {
                        isUpdated = true
                        send(update.file)
                    }
                }
            }
        }
        val latest = client.request(GetFile(fileId = file.id)).getOrNull() ?: return@channelFlow
        // Workaround: an answer handled after an update may be older than it, and no update would follow.
        order.withLock { if (!isUpdated) send(latest) }
    }.distinctUntilChanged()

    override fun status(file: File): Flow<MediaResourceStatus> = combine(
        file(file),
        downloads.pausedFileIds.map { file.id in it }.distinctUntilChanged(),
    ) { latest, isPaused -> latest.status(isPaused) }.distinctUntilChanged()

    // Adapted from Telegram X's TdlibFilesManager: the download goes when the last one waiting for it leaves.
    override suspend fun downloadFile(
        file: File,
        priority: FilePriority,
    ): Either<TelegramError, File> {
        waiters.withLock { waiting[file.id] = (waiting[file.id] ?: 0) + 1 }
        var result: Either<TelegramError, File>? = null
        try {
            val request = DownloadFile(fileId = file.id, priority = priority.value, synchronous = true)
            return client.request(request).also { result = it }
        } finally {
            withContext(NonCancellable) {
                val isLast = waiters.withLock {
                    val left = (waiting[file.id] ?: 1) - 1
                    if (left == 0) waiting.remove(file.id) else waiting[file.id] = left
                    left == 0
                }
                if (isLast && result == null) {
                    client.request(CancelDownloadFile(fileId = file.id, onlyIfPending = false))
                }
            }
        }
    }

    override suspend fun prefetchFile(
        file: File,
        priority: FilePriority,
    ): Either<TelegramError, Unit> =
        client.request(DownloadFile(fileId = file.id, priority = priority.value, synchronous = false)).map { }

    override suspend fun cancelDownloadFile(file: File): Either<TelegramError, Unit> =
        client.request(CancelDownloadFile(fileId = file.id, onlyIfPending = false)).map { }

    override suspend fun readFilePart(file: File): Either<TelegramError, ByteArray> =
        client.request(ReadFilePart(fileId = file.id)).map { it.data }

    override suspend fun inputFile(file: PlatformFile): Either<TelegramError, InputFile> = inputFiles.inputFile(file)

    // Adapted from TelegramCore's fetchedMediaResource over a range: TDLib downloads the part, then it is read.
    override suspend fun downloadFilePart(
        file: File,
        offset: Long,
        count: Long,
        priority: FilePriority,
    ): Either<TelegramError, ByteArray> = partLock(file.id).withLock {
        either {
            var attempts = 0
            // Workaround: TDLib ends a download another downloadFile took over with 200, so the downloaded prefix decides.
            while (client.request(GetFileDownloadedPrefixSize(fileId = file.id, offset = offset)).bind().size < count) {
                ensure(attempts++ < PART_ATTEMPTS) { TelegramError.Unavailable("The part wasn't downloaded") }
                val request = DownloadFile(
                    fileId = file.id,
                    priority = priority.value,
                    offset = offset,
                    limit = count,
                    synchronous = true,
                )
                client.request(request).onLeft { error ->
                    ensure((error as? TelegramError.Request)?.code == TAKEN_OVER) { error }
                }
            }
            client.request(ReadFilePart(fileId = file.id, offset = offset, count = count)).bind().data
        }
    }

    override suspend fun streamUrl(
        file: File,
        mimeType: String,
    ): Either<TelegramError, String> = TelegramError.Unavailable("A player reads TDLib's files off the web").left()

    private suspend fun partLock(fileId: Int): Mutex = partLocks.withLock { parts.getOrPut(fileId) { Mutex() } }

    override suspend fun preliminaryUploadFile(
        file: InputFile,
        fileType: FileType?,
        priority: FilePriority,
    ): Either<TelegramError, File> =
        client.request(PreliminaryUploadFile(file = file, fileType = fileType, priority = priority.value))

    override suspend fun cancelPreliminaryUploadFile(fileId: Int): Either<TelegramError, Unit> =
        client.request(CancelPreliminaryUploadFile(fileId = fileId)).map { }

    override suspend fun getStorageStatistics(chatLimit: Int): Either<TelegramError, StorageStatistics> =
        client.request(GetStorageStatistics(chatLimit = chatLimit))

    override suspend fun optimizeStorage(
        size: Long,
        ttl: Int,
        count: Int,
        fileTypes: List<FileType>,
        chatIds: List<Long>,
        excludeChatIds: List<Long>,
    ): Either<TelegramError, StorageStatistics> = client.request(
        OptimizeStorage(
            size = size,
            ttl = ttl,
            count = count,
            immunityDelay = -1,
            fileTypes = fileTypes,
            chatIds = chatIds,
            excludeChatIds = excludeChatIds,
            returnDeletedFileStatistics = false,
            chatLimit = 0,
        ),
    )

    private companion object {
        const val PART_ATTEMPTS = 8

        // Copied from TDLib's FileManager::download_file: "Canceled by another downloadFile request".
        const val TAKEN_OVER = 200
    }
}
