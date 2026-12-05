package com.xbot.kotogram.feature.auth.impl.screen.auth

import androidx.lifecycle.ViewModel
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository
import com.xbot.kotogram.core.telegram.localization.SuggestedLocalizationInfo
import com.xbot.kotogram.core.telegram.localization.SuggestedLocalizationRepository
import com.xbot.kotogram.feature.auth.domain.repository.AuthRepository
import io.xbot.tdlib.api.LanguagePackStringValueOrdinary
import kotlinx.coroutines.flow.combine
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer

internal class LanguageSuggestionViewModel(
    private val suggestedLocalizationRepository: SuggestedLocalizationRepository,
    private val localizationRepository: LocalizationRepository,
    private val authRepository: AuthRepository,
) : ViewModel(),
    OrbitContainerHost<LanguageSuggestionState, LanguageSuggestionState, Nothing> {

    override val container = orbitContainer<LanguageSuggestionState, Nothing>(LanguageSuggestionState()) {
        combine(
            suggestedLocalizationRepository.currentlySuggestedLocalization(extractKeys = [CONTINUE_ON_LANGUAGE]),
            authRepository.isFirstSignIn,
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
