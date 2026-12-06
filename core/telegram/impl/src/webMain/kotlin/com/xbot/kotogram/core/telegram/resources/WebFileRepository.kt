package com.xbot.kotogram.core.telegram.resources

import arrow.core.Either
import arrow.core.right
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.request
import io.xbot.tdlib.api.DeleteFile
import io.xbot.tdlib.api.File
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async

// Adapted from tdweb's TdClient.saveFile: a finished download moves into the browser's storage on its first read.
internal class WebFileRepository(
    private val files: FileRepository,
    private val cache: WebFileCache,
    private val client: TdClient,
    private val instance: TdlibInstance,
) : FileRepository by files {
    private val reads = HashMap<String, Deferred<Either<TelegramError, ByteArray>>>()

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
            instance.scope
                .async { cache.read(uniqueId)?.right() ?: moveToCache(file, uniqueId) }
                .also { it.invokeOnCompletion { reads.remove(uniqueId) } }
        }
        return read.await()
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
}
