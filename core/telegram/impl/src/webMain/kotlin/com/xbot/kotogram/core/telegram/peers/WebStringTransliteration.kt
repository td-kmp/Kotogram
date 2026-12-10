package com.xbot.kotogram.core.telegram.peers

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

// Adapted from CoreFoundation's CFStringTransform: the same ICU transforms, run by ICU 79.1 in wasm (impl/icu).
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class WebStringTransliteration : StringTransliteration {
    override fun stripCombiningMarks(string: String): String = icuStripCombiningMarks(string)

    override fun toLatin(string: String): String = icuToLatin(string)
}
