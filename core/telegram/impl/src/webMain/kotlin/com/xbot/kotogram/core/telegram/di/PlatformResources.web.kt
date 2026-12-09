package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountDirectories
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.resources.DefaultFileRepository
import com.xbot.kotogram.core.telegram.resources.FileRepository
import com.xbot.kotogram.core.telegram.resources.FileStreams
import com.xbot.kotogram.core.telegram.resources.GeneratedFiles
import com.xbot.kotogram.core.telegram.resources.InputFiles
import com.xbot.kotogram.core.telegram.resources.MountedInputFiles
import com.xbot.kotogram.core.telegram.resources.WebFileCache
import com.xbot.kotogram.core.telegram.resources.WebFileRepository
import com.xbot.kotogram.core.telegram.resources.WorkerFiles
import com.xbot.kotogram.core.telegram.store.AccountClient
import kotlinx.coroutines.CoroutineScope

internal actual fun platformFileRepository(
    files: DefaultFileRepository,
    accountId: AccountRecordId,
    directories: AccountDirectories,
    client: AccountClient,
    scope: CoroutineScope,
): FileRepository =
    WebFileRepository(files, WebFileCache(accountId, directories), client, scope, accountId, fileStreams)

private val workerFiles by lazy { WorkerFiles(tdlibWorker) }

private val fileStreams by lazy { FileStreams() }

internal actual fun platformInputFiles(generated: GeneratedFiles): InputFiles = MountedInputFiles(workerFiles)
