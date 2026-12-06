package com.xbot.kotogram.core.telegram.localization

import com.xbot.kotogram.core.telegram.extensions.suggestedLocalizationInfo
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest

// Adapted from TelegramUI's ChatListController offer: not English, not in use and not seen before.
internal class DefaultSuggestedLocalizationRepository(
    private val client: TdClient,
    private val suggested: SuggestedLanguagePack,
    private val localizations: DefaultLocalizationRepository,
    private val store: SuggestedLocalizationStore,
) : SuggestedLocalizationRepository {
    private val offeredLanguagePackId: Flow<String?> = combine(
        suggested.languagePackId,
        localizations.languagePackId,
        store.seenLanguagePackId,
    ) { suggestedId, inUse, seen ->
        suggestedId.takeIf { it.isNotEmpty() && it != BUNDLED_LANGUAGE_PACK_ID && it != inUse && it != seen }
    }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun currentlySuggestedLocalization(extractKeys: List<String>): Flow<SuggestedLocalizationInfo?> =
        offeredLanguagePackId.mapLatest { languagePackId ->
            languagePackId?.let { client.suggestedLocalizationInfo(it, extractKeys).getOrNull() }
        }

    override suspend fun markSuggestedLocalizationAsSeen(languagePackId: String) = store.markAsSeen(languagePackId)
}
