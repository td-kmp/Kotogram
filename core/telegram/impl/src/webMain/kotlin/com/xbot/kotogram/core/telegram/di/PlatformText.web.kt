package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.peers.SegmenterWordTokenizer
import com.xbot.kotogram.core.telegram.peers.StringTransliteration
import com.xbot.kotogram.core.telegram.peers.WebStringTransliteration
import com.xbot.kotogram.core.telegram.peers.WordTokenizer

internal actual fun platformStringTransliteration(): StringTransliteration = WebStringTransliteration()

internal actual fun platformWordTokenizer(): WordTokenizer = SegmenterWordTokenizer()
