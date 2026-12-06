package com.xbot.kotogram.core.media.di

import coil3.PlatformContext
import org.koin.core.scope.Scope

// Workaround: the web's TDLib runs in a worker that owns the files, so their bytes come through readFilePart.
internal actual val platformReadsFilePaths: Boolean = false

internal actual fun Scope.platformContext(): PlatformContext = PlatformContext.INSTANCE
