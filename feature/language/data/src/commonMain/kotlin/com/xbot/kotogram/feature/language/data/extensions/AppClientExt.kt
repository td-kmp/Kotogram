package com.xbot.kotogram.feature.language.data.extensions

import arrow.core.Either
import arrow.core.raise.either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.AppClient
import com.xbot.kotogram.feature.language.domain.model.LanguagePack
import io.xbot.tdlib.api.GetLanguagePackStrings
import io.xbot.tdlib.api.LanguagePackInfo
import io.xbot.tdlib.api.LanguagePackStringValue

internal suspend fun AppClient.languagePack(info: LanguagePackInfo): Either<TelegramError, LanguagePack> = either {
    val strings = strings(info.id).bind()
    val baseStrings = if (info.baseLanguagePackId.isEmpty()) emptyMap() else strings(info.baseLanguagePackId).bind()
    LanguagePack(info, strings, baseStrings)
}

private suspend fun AppClient.strings(
    languagePackId: String,
): Either<TelegramError, Map<String, LanguagePackStringValue>> =
    send(GetLanguagePackStrings(languagePackId = languagePackId, keys = [])).map { it.toMap() }
