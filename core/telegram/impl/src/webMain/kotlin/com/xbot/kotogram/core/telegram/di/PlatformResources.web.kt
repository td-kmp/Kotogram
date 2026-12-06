package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.resources.DefaultFileRepository
import com.xbot.kotogram.core.telegram.resources.FileRepository
import com.xbot.kotogram.core.telegram.resources.FileStreams
import com.xbot.kotogram.core.telegram.resources.InputFiles
import com.xbot.kotogram.core.telegram.resources.MountedInputFiles
import com.xbot.kotogram.core.telegram.resources.WebFileCache
import com.xbot.kotogram.core.telegram.resources.WebFileRepository
import com.xbot.kotogram.core.telegram.resources.WorkerFiles
import org.koin.core.scope.Scope

internal actual fun Scope.platformFileRepository(files: DefaultFileRepository): FileRepository =
    WebFileRepository(files, WebFileCache(get(), get()), get(), get(), fileStreams)

private val workerFiles by lazy { WorkerFiles(tdlibWorker) }

private val fileStreams by lazy { FileStreams() }

internal actual fun Scope.platformInputFiles(): InputFiles = MountedInputFiles(workerFiles)
