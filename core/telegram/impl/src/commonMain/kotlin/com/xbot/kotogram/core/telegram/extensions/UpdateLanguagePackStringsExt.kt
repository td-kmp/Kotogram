package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.localization.LOCALIZATION_TARGET
import io.xbot.tdlib.api.LanguagePackInfo
import io.xbot.tdlib.api.UpdateLanguagePackStrings

internal fun UpdateLanguagePackStrings.changes(info: LanguagePackInfo): Boolean =
    localizationTarget == LOCALIZATION_TARGET &&
        (languagePackId == info.id || languagePackId == info.baseLanguagePackId)
