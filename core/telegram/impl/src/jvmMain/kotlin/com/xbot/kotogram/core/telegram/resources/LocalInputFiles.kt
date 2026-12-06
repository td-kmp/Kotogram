package com.xbot.kotogram.core.telegram.resources

import arrow.core.Either
import arrow.core.right
import com.xbot.kotogram.core.telegram.TelegramError
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath
import io.xbot.tdlib.api.InputFile
import io.xbot.tdlib.api.InputFileLocal

internal class LocalInputFiles : InputFiles {
    override suspend fun inputFile(file: PlatformFile): Either<TelegramError, InputFile> =
        InputFileLocal(path = file.absolutePath()).right()
}
