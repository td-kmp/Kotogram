package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.resources.DefaultFileRepository
import com.xbot.kotogram.core.telegram.resources.FileRepository
import org.koin.core.scope.Scope

internal actual fun Scope.platformFileRepository(files: DefaultFileRepository): FileRepository = files
