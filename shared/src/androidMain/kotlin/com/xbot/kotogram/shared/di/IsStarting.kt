package com.xbot.kotogram.shared.di

import com.xbot.kotogram.core.resources.LocalizationSource
import com.xbot.kotogram.core.telegram.account.SharedAccountContext
import com.xbot.kotogram.shared.extensions.toRoute
import org.koin.mp.KoinPlatform

fun isStarting(): Boolean {
    val koin = KoinPlatform.getKoin()
    val active = koin.get<SharedAccountContext>().active.value
    val shown = active.primary?.authorizationState ?: active.currentAuth?.authorizationState
    return koin.get<LocalizationSource>().localization.value == null ||
        shown == null ||
        shown.value.toRoute() == null
}
