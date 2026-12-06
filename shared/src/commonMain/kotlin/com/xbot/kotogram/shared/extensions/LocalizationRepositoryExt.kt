package com.xbot.kotogram.shared.extensions

import com.xbot.kotogram.core.resources.BundledLocalization
import com.xbot.kotogram.core.resources.Localization
import com.xbot.kotogram.core.resources.extensions.toLocalization
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository

internal val LocalizationRepository.localization: Localization
    get() = state.value.toLocalization() ?: BundledLocalization
