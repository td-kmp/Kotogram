package com.xbot.kotogram.feature.auth.impl.screen.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xbot.kotogram.core.telegram.account.AccountRepository
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository
import com.xbot.kotogram.core.telegram.localization.SuggestedLocalizationInfo
import com.xbot.kotogram.core.telegram.localization.SuggestedLocalizationRepository
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import io.xbot.tdlib.api.LanguagePackStringValueOrdinary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Inject
@ViewModelKey
@ContributesIntoMap(AccountScope::class)
internal class LanguageSuggestionViewModel(
    private val suggestedLocalizationRepository: SuggestedLocalizationRepository,
    private val localizationRepository: LocalizationRepository,
    private val accountRepository: AccountRepository,
) : ViewModel() {

    val state: StateFlow<LanguageSuggestionState>
        field = MutableStateFlow(LanguageSuggestionState())

    init {
        viewModelScope.launch {
            combine(
                suggestedLocalizationRepository.currentlySuggestedLocalization(extractKeys = [CONTINUE_ON_LANGUAGE]),
                accountRepository.activeAccounts.map { it.accounts.isEmpty() }.distinctUntilChanged(),
            ) { info, isFirst ->
                info?.takeIf { isFirst }?.let(::suggestionOf)
            }.collect { suggestion -> state.update { it.copy(suggestion = suggestion) } }
        }
    }

    fun onAction(action: LanguageSuggestionAction) {
        when (action) {
            OnContinueClick -> onContinueClick()
        }
    }

    private fun onContinueClick() = viewModelScope.launch {
        val suggestion = state.value.suggestion ?: return@launch
        if (state.value.isSwitching) return@launch
        state.update { it.copy(isSwitching = true) }
        suggestedLocalizationRepository.markSuggestedLocalizationAsSeen(suggestion.languagePackId)
        localizationRepository.downloadAndApplyLocalization(suggestion.languagePackId)
        state.update { it.copy(isSwitching = false) }
    }

    private fun suggestionOf(info: SuggestedLocalizationInfo): LanguageSuggestionState.Suggestion? {
        val text = info.extractedEntries[CONTINUE_ON_LANGUAGE] as? LanguagePackStringValueOrdinary ?: return null
        return LanguageSuggestionState.Suggestion(languagePackId = info.languagePackId, text = text.value)
    }

    private companion object {
        const val CONTINUE_ON_LANGUAGE = "Login.ContinueOnLanguage"
    }
}
