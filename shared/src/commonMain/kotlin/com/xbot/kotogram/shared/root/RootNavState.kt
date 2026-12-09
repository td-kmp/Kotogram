package com.xbot.kotogram.shared.root

import com.xbot.kotogram.core.resources.Localization

sealed interface RootNavState {
    data object Splash : RootNavState

    data class Ready(
        val localization: Localization,
        val routes: List<RootRoute>,
    ) : RootNavState
}
