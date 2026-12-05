package com.xbot.kotogram.feature.language.data.extensions

import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.feature.language.domain.model.LanguageError

internal fun TelegramError.toLanguageError(): LanguageError = LanguageError.Unknown(toString())
