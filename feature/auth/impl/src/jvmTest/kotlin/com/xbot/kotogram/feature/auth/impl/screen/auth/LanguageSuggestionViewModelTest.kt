package com.xbot.kotogram.feature.auth.impl.screen.auth

import androidx.lifecycle.viewModelScope
import com.xbot.kotogram.core.telegram.localization.SuggestedLocalizationInfo
import com.xbot.kotogram.feature.auth.impl.FakeAccountRepository
import com.xbot.kotogram.feature.auth.impl.FakeLocalizationRepository
import com.xbot.kotogram.feature.auth.impl.FakeSuggestedLocalizationRepository
import io.xbot.tdlib.api.LanguagePackStringValueOrdinary
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LanguageSuggestionViewModelTest {
    private val accounts = FakeAccountRepository()
    private val localizations = FakeLocalizationRepository()
    private val suggestions = FakeSuggestedLocalizationRepository()
    private val russian = SuggestedLocalizationInfo(
        languagePackId = "ru",
        extractedEntries = mapOf(CONTINUE_ON_LANGUAGE to LanguagePackStringValueOrdinary("Продолжить на русском")),
        availableLocalizations = [],
    )

    @Test
    fun theServersLanguageIsOfferedAtTheFirstSignIn() = runTest {
        suggestions.suggestion.value = russian
        assertEquals(LanguageSuggestionState.Suggestion("ru", "Продолжить на русском"), state().suggestion)
        assertEquals([[CONTINUE_ON_LANGUAGE]], suggestions.extractedKeys)
    }

    @Test
    fun noLanguageIsOfferedWhenAnotherAccountIsSignedIn() = runTest {
        suggestions.suggestion.value = russian
        accounts.signInAnotherAccount()
        assertNull(state().suggestion)
    }

    @Test
    fun aPackWithoutTheStringOffersNothing() = runTest {
        suggestions.suggestion.value = russian.copy(extractedEntries = emptyMap())
        assertNull(state().suggestion)
    }

    @Test
    fun continuingMarksTheLanguageSeenAndSwitchesToIt() = runTest {
        suggestions.suggestion.value = russian
        localizations.switched = CompletableDeferred()
        assertTrue(state(LanguageSuggestionAction.OnContinueClick).isSwitching)
        assertEquals(["ru"], suggestions.seen)
        assertEquals(["ru"], localizations.applied)
    }

    private suspend fun TestScope.state(action: LanguageSuggestionAction? = null): LanguageSuggestionState {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = LanguageSuggestionViewModel(suggestions, localizations, accounts)
            runCurrent()
            action?.let(viewModel::onAction)
            runCurrent()
            return viewModel.state.value.also { viewModel.viewModelScope.cancel() }
        } finally {
            Dispatchers.resetMain()
        }
    }
}

private const val CONTINUE_ON_LANGUAGE = "Login.ContinueOnLanguage"
