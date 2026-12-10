package com.xbot.kotogram.core.telegram.resources

import arrow.core.Either
import arrow.core.right
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.copyTo
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.size
import io.xbot.tdlib.api.InputFile

// Adapted from Telegram X's TD.createDocumentFile: a picked file, maybe security-scoped, is copied once TDLib asks.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class CopiedInputFiles(
    private val generated: GeneratedFiles,
) : InputFiles {
    override suspend fun inputFile(file: PlatformFile): Either<TelegramError, InputFile> =
        generated.add(file.name, file.size()) { file.copyTo(PlatformFile(it)) }.right()
}
