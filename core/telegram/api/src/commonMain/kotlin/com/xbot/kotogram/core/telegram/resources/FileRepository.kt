package com.xbot.kotogram.core.telegram.resources

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.github.vinceglb.filekit.PlatformFile
import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.FileType
import io.xbot.tdlib.api.InputFile
import io.xbot.tdlib.api.StorageStatistics
import kotlinx.coroutines.flow.Flow

@Suppress("TooManyFunctions")
interface FileRepository {
    fun file(file: File): Flow<File>

    fun status(file: File): Flow<MediaResourceStatus>

    suspend fun downloadFile(
        file: File,
        priority: FilePriority,
    ): Either<TelegramError, File>

    suspend fun prefetchFile(
        file: File,
        priority: FilePriority,
    ): Either<TelegramError, Unit>

    suspend fun cancelDownloadFile(file: File): Either<TelegramError, Unit>

    suspend fun readFilePart(file: File): Either<TelegramError, ByteArray>

    suspend fun downloadFilePart(
        file: File,
        offset: Long,
        count: Long,
        priority: FilePriority,
    ): Either<TelegramError, ByteArray>

    suspend fun streamUrl(
        file: File,
        mimeType: String,
    ): Either<TelegramError, String>

    suspend fun inputFile(file: PlatformFile): Either<TelegramError, InputFile>

    suspend fun preliminaryUploadFile(
        file: InputFile,
        fileType: FileType?,
        priority: FilePriority,
    ): Either<TelegramError, File>

    suspend fun cancelPreliminaryUploadFile(fileId: Int): Either<TelegramError, Unit>

    suspend fun getStorageStatistics(chatLimit: Int): Either<TelegramError, StorageStatistics>

    @Suppress("LongParameterList")
    suspend fun optimizeStorage(
        size: Long,
        ttl: Int,
        count: Int,
        fileTypes: List<FileType>,
        chatIds: List<Long>,
        excludeChatIds: List<Long>,
    ): Either<TelegramError, StorageStatistics>
}
