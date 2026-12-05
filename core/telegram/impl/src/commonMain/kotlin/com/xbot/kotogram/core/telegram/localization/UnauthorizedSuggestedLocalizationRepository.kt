package com.xbot.kotogram.core.telegram.localization

import com.xbot.kotogram.core.telegram.extensions.suggestedLocalizationInfo
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest

// Adapted from TelegramCore's TelegramEngineUnauthorized.Localization: the server's suggestion, unless it is in use.
internal class UnauthorizedSuggestedLocalizationRepository(
    private val client: TdClient,
    private val suggested: SuggestedLanguagePack,
    private val localizations: DefaultLocalizationRepository,
    private val store: SuggestedLocalizationStore,
) : SuggestedLocalizationRepository {
    private val offeredLanguagePackId: Flow<String?> =
        combine(suggested.languagePackId, localizations.languagePackId) { suggestedId, inUse ->
            suggestedId.takeIf { it.isNotEmpty() && it != inUse.ifEmpty { BUNDLED_LANGUAGE_PACK_ID } }
        }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun currentlySuggestedLocalization(extractKeys: List<String>): Flow<SuggestedLocalizationInfo?> =
        offeredLanguagePackId.mapLatest { languagePackId ->
            languagePackId?.let { client.suggestedLocalizationInfo(it, extractKeys).getOrNull() }
        }

    override suspend fun markSuggestedLocalizationAsSeen(languagePackId: String) = store.markAsSeen(languagePackId)
}
