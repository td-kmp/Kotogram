package com.xbot.kotogram.core.telegram.resources

import arrow.core.Either
import arrow.core.right
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath
import io.xbot.tdlib.api.InputFile
import io.xbot.tdlib.api.InputFileLocal

@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class LocalInputFiles : InputFiles {
    override suspend fun inputFile(file: PlatformFile): Either<TelegramError, InputFile> =
        InputFileLocal(path = file.absolutePath()).right()
}
