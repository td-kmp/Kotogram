package com.xbot.kotogram.shared

import com.xbot.kotogram.core.resources.Localization

sealed interface KotogramAppState {
    data object Loading : KotogramAppState

    data class Ready(
        val localization: Localization,
        val routes: List<AccountRoute>,
    ) : KotogramAppState
}
