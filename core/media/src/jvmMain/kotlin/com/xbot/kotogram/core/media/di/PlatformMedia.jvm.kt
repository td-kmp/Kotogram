package com.xbot.kotogram.core.media.di

import coil3.PlatformContext
import org.koin.core.scope.Scope

internal actual val platformReadsFilePaths: Boolean = true

internal actual fun Scope.platformContext(): PlatformContext = PlatformContext.INSTANCE
