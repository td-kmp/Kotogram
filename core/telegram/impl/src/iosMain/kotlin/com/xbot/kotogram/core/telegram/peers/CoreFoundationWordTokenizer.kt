package com.xbot.kotogram.core.telegram.peers

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.convert
import kotlinx.cinterop.useContents
import platform.CoreFoundation.CFLocaleCopyCurrent
import platform.CoreFoundation.CFRangeMake
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringCreateWithCString
import platform.CoreFoundation.CFStringGetLength
import platform.CoreFoundation.CFStringTokenizerAdvanceToNextToken
import platform.CoreFoundation.CFStringTokenizerCreate
import platform.CoreFoundation.CFStringTokenizerGetCurrentTokenRange
import platform.CoreFoundation.kCFStringEncodingUTF8
import platform.CoreFoundation.kCFStringTokenizerTokenNone
import platform.CoreFoundation.kCFStringTokenizerUnitWord

// Adapted from Telegram iOS's stringIndexTokens: CFStringTokenizer's words in the current locale.
@OptIn(ExperimentalForeignApi::class)
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class CoreFoundationWordTokenizer : WordTokenizer {
    override fun words(string: String): List<String> {
        val text = CFStringCreateWithCString(null, string, kCFStringEncodingUTF8) ?: return []
        val locale = CFLocaleCopyCurrent()
        val tokenizer = CFStringTokenizerCreate(
            null,
            text,
            CFRangeMake(0, CFStringGetLength(text)),
            kCFStringTokenizerUnitWord.convert(),
            locale,
        )
        val found = mutableListOf<String>()
        try {
            while (CFStringTokenizerAdvanceToNextToken(tokenizer) != kCFStringTokenizerTokenNone) {
                CFStringTokenizerGetCurrentTokenRange(tokenizer).useContents {
                    val isWord = location >= 0 && length > 0
                    if (isWord) found += string.substring(location.toInt(), (location + length).toInt())
                }
            }
        } finally {
            CFRelease(tokenizer)
            CFRelease(locale)
            CFRelease(text)
        }
        return found
    }
}
