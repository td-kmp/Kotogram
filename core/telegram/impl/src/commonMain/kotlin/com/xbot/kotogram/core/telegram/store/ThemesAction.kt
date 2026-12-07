package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Background

internal sealed interface ThemesAction : AccountAction {
    data class InstalledBackgroundsLoaded(
        val forDarkTheme: Boolean,
        val backgrounds: List<Background>,
    ) : ThemesAction

    data class InstalledBackgroundRemoved(
        val backgroundId: Long,
    ) : ThemesAction
}
