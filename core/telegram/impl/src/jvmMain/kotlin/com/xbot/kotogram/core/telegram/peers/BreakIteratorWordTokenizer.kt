package com.xbot.kotogram.core.telegram.peers

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.text.BreakIterator
import java.util.Locale

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class BreakIteratorWordTokenizer : WordTokenizer {
    override fun words(string: String): List<String> {
        val words = BreakIterator.getWordInstance(Locale.getDefault())
        words.setText(string)
        val found = mutableListOf<String>()
        var start = words.first()
        var end = words.next()
        while (end != BreakIterator.DONE) {
            val word = string.substring(start, end)
            if (word.any(Char::isLetterOrDigit)) found += word
            start = end
            end = words.next()
        }
        return found
    }
}
