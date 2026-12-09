package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.localization.LanguagePack
import io.xbot.tdlib.api.LanguagePackString
import io.xbot.tdlib.api.LanguagePackStringValue
import io.xbot.tdlib.api.LanguagePackStringValueDeleted
import io.xbot.tdlib.api.UpdateLanguagePackStrings

internal fun LanguagePack.applying(update: UpdateLanguagePackStrings): LanguagePack = when (update.languagePackId) {
    info.id -> copy(strings = strings.applying(update.strings))
    info.baseLanguagePackId -> copy(baseStrings = baseStrings.applying(update.strings))
    else -> this
}

private fun Map<String, LanguagePackStringValue>.applying(
    changes: List<LanguagePackString>,
): Map<String, LanguagePackStringValue> = toMutableMap().apply {
    for (change in changes) {
        when (val value = change.value) {
            null, is LanguagePackStringValueDeleted -> remove(change.key)
            else -> put(change.key, value)
        }
    }
}
