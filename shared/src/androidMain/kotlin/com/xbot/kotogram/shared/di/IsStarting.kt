package com.xbot.kotogram.shared.di

import com.xbot.kotogram.core.telegram.extensions.authorizationState
import com.xbot.kotogram.core.telegram.extensions.isLoginStep
import com.xbot.kotogram.core.telegram.localization.LanguageState

fun isStarting(graph: AppGraph): Boolean {
    val active = graph.accounts.active.value
    val signIn = active.signIn
    return graph.localization.state.value == LanguageState.Loading ||
        (active.primary == null && (signIn == null || !signIn.authorizationState.value.isLoginStep))
}
