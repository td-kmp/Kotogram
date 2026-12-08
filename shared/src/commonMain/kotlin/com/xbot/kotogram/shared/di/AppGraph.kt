@file:OptIn(ExperimentalMetroApi::class)

package com.xbot.kotogram.shared.di

import com.xbot.kotogram.core.telegram.account.SharedAccountContext
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository
import dev.zacsweers.metro.CloseableGraph
import dev.zacsweers.metro.ExperimentalMetroApi

interface AppGraph : CloseableGraph {
    val accounts: SharedAccountContext
    val localization: LocalizationRepository
}
