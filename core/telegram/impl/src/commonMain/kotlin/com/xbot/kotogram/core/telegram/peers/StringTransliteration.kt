package com.xbot.kotogram.core.telegram.peers

interface StringTransliteration {
    fun stripCombiningMarks(string: String): String

    fun toLatin(string: String): String
}
