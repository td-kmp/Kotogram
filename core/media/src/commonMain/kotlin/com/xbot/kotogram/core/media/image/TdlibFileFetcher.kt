package com.xbot.kotogram.core.media.image

import arrow.core.getOrElse
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import com.xbot.kotogram.core.media.di.platformReadsFilePaths
import com.xbot.kotogram.core.telegram.resources.FilePriority
import com.xbot.kotogram.core.telegram.resources.FileRepository
import io.xbot.tdlib.api.File
import okio.Buffer
import okio.Path.Companion.toPath

// Adapted from TelegramCore's fetchedMediaResource as PhotoResources reads it: TDLib downloads, the decoder reads.
internal class TdlibFileFetcher(
    private val file: File,
    private val options: Options,
    private val files: FileRepository,
) : Fetcher {
    override suspend fun fetch(): FetchResult {
        val wasLocal = file.local.isDownloadingCompleted
        val downloaded = files.downloadFile(file, FilePriority.Image).getOrElse { throw TdlibFileException(it) }
        val source = if (platformReadsFilePaths) {
            ImageSource(downloaded.local.path.toPath(), options.fileSystem)
        } else {
            val bytes = files.readFilePart(downloaded).getOrElse { throw TdlibFileException(it) }
            ImageSource(Buffer().write(bytes), options.fileSystem)
        }
        return SourceFetchResult(
            source = source,
            mimeType = null,
            dataSource = if (wasLocal) DataSource.DISK else DataSource.NETWORK,
        )
    }

    class Factory(
        private val files: FileRepository,
    ) : Fetcher.Factory<File> {
        override fun create(
            data: File,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher = TdlibFileFetcher(data, options, files)
    }
}
