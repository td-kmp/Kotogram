@file:OptIn(ExperimentalMetroApi::class)

package com.xbot.kotogram.shared.di

import com.xbot.kotogram.core.telegram.account.Accounts
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository
import com.xbot.kotogram.shared.root.NavEntries
import com.xbot.kotogram.shared.root.RootNavStateHolder
import dev.zacsweers.metro.CloseableGraph
import dev.zacsweers.metro.ExperimentalMetroApi

interface AppGraph : CloseableGraph {
    val accounts: Accounts
    val localization: LocalizationRepository
    val rootNav: RootNavStateHolder
    val navEntries: NavEntries
}
