package com.xbot.kotogram.core.telegram.peers

import android.icu.text.Transliterator
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

// Adapted from CoreFoundation's CFStringTransform: the ICU transforms its kCFStringTransform constants name.
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class AndroidStringTransliteration : StringTransliteration {
    private val combiningMarks = Transliterator.getInstance(STRIP_COMBINING_MARKS)
    private val latin = Transliterator.getInstance(TO_LATIN)

    override fun stripCombiningMarks(string: String): String = synchronized(this) {
        combiningMarks.transliterate(string)
    }

    override fun toLatin(string: String): String = synchronized(this) { latin.transliterate(string) }

    private companion object {
        const val STRIP_COMBINING_MARKS = "NFD; [:Mn:] Remove; NFC"
        const val TO_LATIN = "Any-Latin"
    }
}
