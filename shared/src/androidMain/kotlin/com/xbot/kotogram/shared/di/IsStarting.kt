package com.xbot.kotogram.shared.di

import com.xbot.kotogram.core.telegram.account.SharedAccountContext
import com.xbot.kotogram.core.telegram.extensions.isLoginStep
import com.xbot.kotogram.core.telegram.localization.LanguageState
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository
import org.koin.mp.KoinPlatform

fun isStarting(): Boolean {
    val koin = KoinPlatform.getKoin()
    val active = koin.get<SharedAccountContext>().active.value
    val signIn = active.currentAuth
    return koin.get<LocalizationRepository>().state.value == LanguageState.Loading ||
        (active.primary == null && (signIn == null || !signIn.authorizationState.value.isLoginStep))
}
