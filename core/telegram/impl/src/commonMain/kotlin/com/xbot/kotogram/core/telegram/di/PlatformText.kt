package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.peers.StringTransliteration
import com.xbot.kotogram.core.telegram.peers.WordTokenizer

internal expect fun platformStringTransliteration(): StringTransliteration

internal expect fun platformWordTokenizer(): WordTokenizer
