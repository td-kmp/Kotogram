package com.xbot.kotogram.core.telegram.peers

interface WordTokenizer {
    fun words(string: String): List<String>
}
