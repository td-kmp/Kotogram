package com.xbot.kotogram.core.telegram.localization

import io.xbot.tdlib.api.LanguagePackInfo

internal interface ChosenLanguageStore {
    suspend fun load(): LanguagePackInfo?

    suspend fun save(info: LanguagePackInfo?)
}
