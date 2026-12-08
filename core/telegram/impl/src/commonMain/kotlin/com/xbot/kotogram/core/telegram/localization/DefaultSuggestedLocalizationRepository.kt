package com.xbot.kotogram.core.telegram.localization

import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.suggestedLocalizationInfo
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AuthorizationStateReady
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest

// Adapted from TelegramUI's ChatListController offer: not English, not in use and not seen before.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultSuggestedLocalizationRepository(
    private val client: TdClient,
    private val accountStore: AccountStore,
    private val localizations: DefaultLocalizationRepository,
    private val store: SuggestedLocalizationStore,
) : SuggestedLocalizationRepository {
    private val offeredLanguagePackId: Flow<String?> = combine(
        accountStore.view { it.options.suggestedLanguagePackId },
        localizations.languagePackId,
        store.seenLanguagePackId,
        client.authorizationState,
    ) { suggestedId, inUse, seen, authorization ->
        if (authorization is AuthorizationStateReady) {
            suggestedId.takeIf { it.isNotEmpty() && it != BUNDLED_LANGUAGE_PACK_ID && it != inUse && it != seen }
        } else {
            suggestedId.takeIf { it.isNotEmpty() && it != inUse.ifEmpty { BUNDLED_LANGUAGE_PACK_ID } }
        }
    }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun currentlySuggestedLocalization(extractKeys: List<String>): Flow<SuggestedLocalizationInfo?> =
        offeredLanguagePackId.mapLatest { languagePackId ->
            languagePackId?.let { client.suggestedLocalizationInfo(it, extractKeys).getOrNull() }
        }

    override suspend fun markSuggestedLocalizationAsSeen(languagePackId: String) = store.markAsSeen(languagePackId)
}
