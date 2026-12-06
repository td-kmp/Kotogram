package com.xbot.kotogram.core.resources.extensions

import com.xbot.kotogram.core.resources.BundledLocalization
import com.xbot.kotogram.core.resources.Localization
import com.xbot.kotogram.core.resources.PackLocalization
import com.xbot.kotogram.core.telegram.localization.LanguageState

fun LanguageState.toLocalization(): Localization? = when (this) {
    Loading -> null
    Bundled -> BundledLocalization
    is Loaded -> PackLocalization(pack)
}
