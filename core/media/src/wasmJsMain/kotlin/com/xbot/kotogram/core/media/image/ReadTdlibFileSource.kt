package com.xbot.kotogram.core.media.image

import arrow.core.getOrElse
import coil3.decode.ImageSource
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.resources.FileRepository
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import io.xbot.tdlib.api.File
import okio.Buffer
import okio.FileSystem

// Workaround: the web's TDLib runs in a worker that owns the files, so their bytes come through readFilePart.
@Inject
@ContributesBinding(AccountScope::class)
internal class ReadTdlibFileSource(
    private val files: FileRepository,
) : TdlibFileSource {
    override suspend fun imageSource(
        file: File,
        fileSystem: FileSystem,
    ): ImageSource {
        val bytes = files.readFilePart(file).getOrElse { throw TdlibFileException(it) }
        return ImageSource(Buffer().write(bytes), fileSystem)
    }
}
