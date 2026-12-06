package com.xbot.kotogram.core.telegram.localization

import io.xbot.tdlib.api.LanguagePackInfo

internal class InMemoryChosenLanguageStore : ChosenLanguageStore {
    var saved: LanguagePackInfo? = null

    override suspend fun load(): LanguagePackInfo? = saved

    override suspend fun save(info: LanguagePackInfo?) {
        saved = info
    }
}
