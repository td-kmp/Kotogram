package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.resources.ContentInputFiles
import com.xbot.kotogram.core.telegram.resources.InputFiles
import org.koin.core.scope.Scope

internal actual fun Scope.platformInputFiles(): InputFiles = ContentInputFiles(get())
