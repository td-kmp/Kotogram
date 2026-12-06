package com.xbot.kotogram.core.telegram.peers

internal interface WordTokenizer {
    fun words(string: String): List<String>
}
