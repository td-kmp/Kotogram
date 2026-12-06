package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.peers.AppleStringTransliteration
import com.xbot.kotogram.core.telegram.peers.CoreFoundationWordTokenizer
import com.xbot.kotogram.core.telegram.peers.StringTransliteration
import com.xbot.kotogram.core.telegram.peers.WordTokenizer

internal actual fun platformStringTransliteration(): StringTransliteration = AppleStringTransliteration()

internal actual fun platformWordTokenizer(): WordTokenizer = CoreFoundationWordTokenizer()
