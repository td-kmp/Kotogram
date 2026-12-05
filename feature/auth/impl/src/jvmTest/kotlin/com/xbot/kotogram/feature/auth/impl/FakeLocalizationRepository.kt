package com.xbot.kotogram.feature.auth.impl

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.localization.LanguageState
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository
import io.xbot.tdlib.api.LanguagePackInfo
import io.xbot.tdlib.api.LocalizationTargetInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow

internal class FakeLocalizationRepository : LocalizationRepository {
    override val state = MutableStateFlow<LanguageState>(LanguageState.Bundled)

    val applied = mutableListOf<String>()

    var switched = CompletableDeferred(Unit)

    override fun synchronizedLocalizationListState(): Flow<LocalizationTargetInfo> = emptyFlow()

    override suspend fun requestLocalizationPreview(languagePackId: String): Either<TelegramError, LanguagePackInfo> =
        TelegramError.NotFound.left()

    override suspend fun downloadAndApplyLocalization(languagePackId: String): Either<TelegramError, Unit> {
        applied += languagePackId
        switched.await()
        return Unit.right()
    }

    override suspend fun removeSavedLocalization(languagePackId: String): Either<TelegramError, Unit> = Unit.right()
}
