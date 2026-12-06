package com.xbot.kotogram.feature.auth.impl.screen.auth

import com.xbot.kotogram.core.telegram.localization.SuggestedLocalizationInfo
import com.xbot.kotogram.feature.auth.impl.FakeAccountRepository
import com.xbot.kotogram.feature.auth.impl.FakeLocalizationRepository
import com.xbot.kotogram.feature.auth.impl.FakeSuggestedLocalizationRepository
import io.xbot.tdlib.api.LanguagePackStringValueOrdinary
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.orbitmvi.orbit.test.testWithInternalState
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
        lateinit var state: LanguageSuggestionState
        LanguageSuggestionViewModel(suggestions, localizations, accounts).testWithInternalState(this) {
            val onCreate = runOnCreate()
            runCurrent()
            action?.let(containerHost::onAction)
            runCurrent()
            state = containerHost.container.stateFlow.value
            onCreate.cancel()
            cancelAndIgnoreRemainingItems()
        }
        return state
    }
}

private const val CONTINUE_ON_LANGUAGE = "Login.ContinueOnLanguage"
