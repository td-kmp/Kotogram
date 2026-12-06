package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.peers.AndroidStringTransliteration
import com.xbot.kotogram.core.telegram.peers.BreakIteratorWordTokenizer
import com.xbot.kotogram.core.telegram.peers.StringTransliteration
import com.xbot.kotogram.core.telegram.peers.WordTokenizer

internal actual fun platformStringTransliteration(): StringTransliteration = AndroidStringTransliteration()

internal actual fun platformWordTokenizer(): WordTokenizer = BreakIteratorWordTokenizer()
