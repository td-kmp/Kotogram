package com.xbot.kotogram.core.telegram.resources

import arrow.core.Either
import arrow.core.left
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.WebFile
import io.xbot.tdlib.api.InputFile
import io.xbot.tdlib.api.InputFileLocal

// Adapted from tdweb's inputFileBlob: a picked file is mounted in the worker with WORKERFS, read as TDLib reads it.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class MountedInputFiles(
    private val files: WorkerFiles,
) : InputFiles {
    override suspend fun inputFile(file: PlatformFile): Either<TelegramError, InputFile> {
        val source = file.webFile as? WebFile.FileWrapper
            ?: return TelegramError.Request(code = NOT_A_FILE, message = "A directory can't be sent").left()
        return files.mount(source.file).map { InputFileLocal(path = it) }
    }

    private companion object {
        const val NOT_A_FILE = 400
    }
}
