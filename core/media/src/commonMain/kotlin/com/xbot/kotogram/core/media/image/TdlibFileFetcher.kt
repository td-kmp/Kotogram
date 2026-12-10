package com.xbot.kotogram.core.media.image

import arrow.core.getOrElse
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import com.xbot.kotogram.core.telegram.resources.FilePriority
import com.xbot.kotogram.core.telegram.resources.FileRepository
import io.xbot.tdlib.api.File

// Adapted from TelegramCore's fetchedMediaResource as PhotoResources reads it: TDLib downloads, the decoder reads.
internal class TdlibFileFetcher(
    private val file: File,
    private val options: Options,
    private val files: FileRepository,
    private val source: TdlibFileSource,
) : Fetcher {
    override suspend fun fetch(): FetchResult {
        val wasLocal = file.local.isDownloadingCompleted
        val downloaded = files.downloadFile(file, FilePriority.Image).getOrElse { throw TdlibFileException(it) }
        return SourceFetchResult(
            source = source.imageSource(downloaded, options.fileSystem),
            mimeType = null,
            dataSource = if (wasLocal) DataSource.DISK else DataSource.NETWORK,
        )
    }

    class Factory(
        private val files: FileRepository,
        private val source: TdlibFileSource,
    ) : Fetcher.Factory<File> {
        override fun create(
            data: File,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher = TdlibFileFetcher(data, options, files, source)
    }
}
