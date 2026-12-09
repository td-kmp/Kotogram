package com.xbot.kotogram.core.media.image

import coil3.decode.ImageSource
import io.xbot.tdlib.api.File
import okio.FileSystem

interface TdlibFileSource {
    suspend fun imageSource(
        file: File,
        fileSystem: FileSystem,
    ): ImageSource
}
