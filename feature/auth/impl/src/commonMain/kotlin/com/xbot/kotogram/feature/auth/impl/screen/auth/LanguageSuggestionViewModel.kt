package com.xbot.kotogram.feature.auth.impl.screen.auth

import androidx.lifecycle.ViewModel
import com.xbot.kotogram.core.telegram.account.AccountRepository
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository
import com.xbot.kotogram.core.telegram.localization.SuggestedLocalizationInfo
import com.xbot.kotogram.core.telegram.localization.SuggestedLocalizationRepository
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import io.xbot.tdlib.api.LanguagePackStringValueOrdinary
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer

@Inject
@ViewModelKey
@ContributesIntoMap(AccountScope::class, binding = binding<ViewModel>())
internal class LanguageSuggestionViewModel(
    private val suggestedLocalizationRepository: SuggestedLocalizationRepository,
    private val localizationRepository: LocalizationRepository,
    private val accountRepository: AccountRepository,
) : ViewModel(),
    OrbitContainerHost<LanguageSuggestionState, LanguageSuggestionState, Nothing> {

    override val container = orbitContainer<LanguageSuggestionState, Nothing>(LanguageSuggestionState()) {
        combine(
            suggestedLocalizationRepository.currentlySuggestedLocalization(extractKeys = [CONTINUE_ON_LANGUAGE]),
            accountRepository.activeAccounts.map { it.accounts.isEmpty() }.distinctUntilChanged(),
        ) { info, isFirst ->
            info?.takeIf { isFirst }?.let(::suggestionOf)
        }.collect { suggestion -> reduce { state.copy(suggestion = suggestion) } }
    }

    fun onAction(action: LanguageSuggestionAction) {
        when (action) {
            OnContinueClick -> onContinueClick()
        }
    }

    private fun onContinueClick() = intent {
        val suggestion = state.suggestion ?: return@intent
        if (state.isSwitching) return@intent
        reduce { state.copy(isSwitching = true) }
        suggestedLocalizationRepository.markSuggestedLocalizationAsSeen(suggestion.languagePackId)
        localizationRepository.downloadAndApplyLocalization(suggestion.languagePackId)
        reduce { state.copy(isSwitching = false) }
    }

    private fun suggestionOf(info: SuggestedLocalizationInfo): LanguageSuggestionState.Suggestion? {
        val text = info.extractedEntries[CONTINUE_ON_LANGUAGE] as? LanguagePackStringValueOrdinary ?: return null
        return LanguageSuggestionState.Suggestion(languagePackId = info.languagePackId, text = text.value)
    }

    private companion object {
        const val CONTINUE_ON_LANGUAGE = "Login.ContinueOnLanguage"
    }
}
