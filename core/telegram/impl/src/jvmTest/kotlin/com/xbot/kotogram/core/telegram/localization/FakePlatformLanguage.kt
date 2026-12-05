package com.xbot.kotogram.core.telegram.localization

import kotlinx.coroutines.flow.MutableStateFlow

internal class FakePlatformLanguage(
    chosenInSystem: String? = null,
) : PlatformLanguage {
    override val languagePackId = MutableStateFlow(chosenInSystem)

    val synced = mutableListOf<String>()

    override fun sync(languagePackId: String) {
        synced += languagePackId
    }
}
