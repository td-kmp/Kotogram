package com.xbot.kotogram.core.media.di

import coil3.PlatformContext
import org.koin.core.scope.Scope

internal expect val platformReadsFilePaths: Boolean

internal expect fun Scope.platformContext(): PlatformContext
