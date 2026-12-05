package com.xbot.kotogram.feature.auth.impl.screen.auth

internal data class LanguageSuggestionState(
    val suggestion: Suggestion? = null,
    val isSwitching: Boolean = false,
) {
    data class Suggestion(
        val languagePackId: String,
        val text: String,
    )
}
