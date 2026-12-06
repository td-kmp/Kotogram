package com.xbot.kotogram.core.telegram.localization

internal const val LOCALIZATION_TARGET = "macos"
internal const val BUNDLED_LANGUAGE_PACK_ID = "en"

internal fun languagePackIdOf(languageTag: String): String = languageTag.lowercase()
