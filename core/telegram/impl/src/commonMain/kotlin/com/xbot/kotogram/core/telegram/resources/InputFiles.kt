package com.xbot.kotogram.core.telegram.resources

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.github.vinceglb.filekit.PlatformFile
import io.xbot.tdlib.api.InputFile

internal interface InputFiles {
    suspend fun inputFile(file: PlatformFile): Either<TelegramError, InputFile>
}
