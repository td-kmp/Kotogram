package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.resources.DefaultFileRepository
import com.xbot.kotogram.core.telegram.resources.FileRepository
import com.xbot.kotogram.core.telegram.resources.WebFileCache
import com.xbot.kotogram.core.telegram.resources.WebFileRepository
import org.koin.core.scope.Scope

internal actual fun Scope.platformFileRepository(files: DefaultFileRepository): FileRepository =
    WebFileRepository(files, WebFileCache(get(), get()), get(), get())
