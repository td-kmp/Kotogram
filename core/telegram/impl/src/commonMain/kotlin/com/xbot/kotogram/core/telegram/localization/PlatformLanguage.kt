package com.xbot.kotogram.core.telegram.localization

import kotlinx.coroutines.flow.Flow

internal interface PlatformLanguage {
    val languagePackId: Flow<String?>

    fun sync(languagePackId: String)
}
