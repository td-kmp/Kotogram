package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.LanguagePackStringValue
import io.xbot.tdlib.api.LanguagePackStringValueDeleted
import io.xbot.tdlib.api.LanguagePackStrings

internal fun LanguagePackStrings.toMap(): Map<String, LanguagePackStringValue> =
    strings.filter { it.value !is LanguagePackStringValueDeleted }.associate { it.key to it.value }
