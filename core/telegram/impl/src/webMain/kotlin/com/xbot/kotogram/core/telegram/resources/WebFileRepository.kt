package com.xbot.kotogram.core.telegram.resources

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import arrow.core.right
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.DeleteFile
import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.GetFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.job

// Adapted from tdweb's TdClient.saveFile: a finished download moves into the browser's storage on its first read.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class, priority = 1)
internal class WebFileRepository(
    private val files: DefaultFileRepository,
    private val cache: WebFileCache,
    private val client: AccountClient,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val accountId: AccountRecordId,
    private val streams: FileStreams,
) : FileRepository by files {
    private val reads = HashMap<String, Deferred<Either<TelegramError, ByteArray>>>()
    private var isStreaming = false

    override suspend fun downloadFile(
        file: File,
        priority: FilePriority,
    ): Either<TelegramError, File> = if (isCached(file)) file.right() else files.downloadFile(file, priority)

    override suspend fun prefetchFile(
        file: File,
        priority: FilePriority,
    ): Either<TelegramError, Unit> = if (isCached(file)) Unit.right() else files.prefetchFile(file, priority)

    override suspend fun readFilePart(file: File): Either<TelegramError, ByteArray> {
        val uniqueId = file.remote.uniqueId
        if (uniqueId.isEmpty()) return files.readFilePart(file)
        val read = reads.getOrPut(uniqueId) {
            scope
                .async { cache.read(uniqueId)?.right() ?: moveToCache(file, uniqueId) }
                .also { it.invokeOnCompletion { reads.remove(uniqueId) } }
        }
        return read.await()
    }

    override suspend fun streamUrl(
        file: File,
        mimeType: String,
    ): Either<TelegramError, String> {
        if (!isStreaming) {
            isStreaming = true
            scope.coroutineContext.job.invokeOnCompletion { streams.remove(accountId) }
        }
        return streams.url(accountId, file, mimeType) { fileId, start, end -> part(fileId, start, end) }
    }

    private suspend fun part(
        fileId: Int,
        start: Long,
        end: Long,
    ): Either<TelegramError, StreamPart> = either {
        val file = client.request(GetFile(fileId = fileId)).bind()
        val size = file.size.takeIf { it > 0 } ?: file.expectedSize
        ensure(start >= 0 && start < size) { TelegramError.Request(code = OUT_OF_RANGE, message = "No such part") }
        val last = minOf(end, size - 1)
        val data = files.downloadFilePart(file, start, last - start + 1, FilePriority.StreamingDefault).bind()
        StreamPart(data = data, start = start, end = last, size = size)
    }

    private suspend fun isCached(file: File): Boolean {
        val uniqueId = file.remote.uniqueId
        return uniqueId.isNotEmpty() && (uniqueId in reads || cache.contains(uniqueId))
    }

    private suspend fun moveToCache(
        file: File,
        uniqueId: String,
    ): Either<TelegramError, ByteArray> = files.readFilePart(file).onRight { data ->
        if (cache.write(uniqueId, data)) client.request(DeleteFile(fileId = file.id))
    }

    private companion object {
        const val OUT_OF_RANGE = 416
    }
}
