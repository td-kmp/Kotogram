package com.xbot.kotogram.core.telegram.peers

// Adapted from CoreFoundation's CFStringTransform: the same ICU transforms, run by ICU 79.1 in wasm (impl/icu).
internal class WebStringTransliteration : StringTransliteration {
    override fun stripCombiningMarks(string: String): String = icuStripCombiningMarks(string)

    override fun toLatin(string: String): String = icuToLatin(string)
}
