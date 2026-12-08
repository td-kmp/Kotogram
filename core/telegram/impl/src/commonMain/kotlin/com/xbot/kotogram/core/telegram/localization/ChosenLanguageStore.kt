package com.xbot.kotogram.core.telegram.localization

import io.xbot.tdlib.api.LanguagePackInfo

interface ChosenLanguageStore {
    suspend fun load(): LanguagePackInfo?

    suspend fun save(info: LanguagePackInfo?)
}
