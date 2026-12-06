package com.xbot.kotogram.core.telegram.localization

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.LanguagePackInfo
import io.xbot.tdlib.api.LocalizationTargetInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface LocalizationRepository {
    val state: StateFlow<LanguageState>

    fun synchronizedLocalizationListState(): Flow<LocalizationTargetInfo>

    suspend fun requestLocalizationPreview(languagePackId: String): Either<TelegramError, LanguagePackInfo>

    suspend fun downloadAndApplyLocalization(languagePackId: String): Either<TelegramError, Unit>

    suspend fun removeSavedLocalization(languagePackId: String): Either<TelegramError, Unit>
}
