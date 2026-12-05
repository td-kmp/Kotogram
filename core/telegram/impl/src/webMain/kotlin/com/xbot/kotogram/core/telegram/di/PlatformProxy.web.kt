package com.xbot.kotogram.core.telegram.di

// Workaround: TDLib's web build answers addProxy with "unsupported for the platform".
internal actual val platformSupportsProxies: Boolean = false

internal actual val platformSupportsWebProxies: Boolean = false
