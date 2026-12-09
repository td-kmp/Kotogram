package com.xbot.kotogram.core.media.image

import coil3.decode.ImageSource
import com.xbot.kotogram.core.telegram.di.AccountScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import io.xbot.tdlib.api.File
import okio.FileSystem
import okio.Path.Companion.toPath

@Inject
@ContributesBinding(AccountScope::class)
internal class PathTdlibFileSource : TdlibFileSource {
    override suspend fun imageSource(
        file: File,
        fileSystem: FileSystem,
    ): ImageSource = ImageSource(file.local.path.toPath(), fileSystem)
}
