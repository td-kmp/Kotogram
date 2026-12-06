package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.resources.InputFiles
import com.xbot.kotogram.core.telegram.resources.LocalInputFiles
import org.koin.core.scope.Scope

internal actual fun Scope.platformInputFiles(): InputFiles = LocalInputFiles()
