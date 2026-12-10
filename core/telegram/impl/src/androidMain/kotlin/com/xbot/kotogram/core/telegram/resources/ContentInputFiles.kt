package com.xbot.kotogram.core.telegram.resources

import arrow.core.Either
import arrow.core.right
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.github.vinceglb.filekit.AndroidFile
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.copyTo
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.size
import io.xbot.tdlib.api.InputFile
import io.xbot.tdlib.api.InputFileLocal

// Adapted from Telegram X's TD.createInputFile: TDLib can't open a content:// Uri, so the file is generated from it.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class ContentInputFiles(
    private val generated: GeneratedFiles,
) : InputFiles {
    override suspend fun inputFile(file: PlatformFile): Either<TelegramError, InputFile> =
        when (val source = file.androidFile) {
            is AndroidFile.FileWrapper -> InputFileLocal(path = source.file.absolutePath)
            is AndroidFile.UriWrapper -> generated.add(file.name, file.size()) { file.copyTo(PlatformFile(it)) }
        }.right()
}
