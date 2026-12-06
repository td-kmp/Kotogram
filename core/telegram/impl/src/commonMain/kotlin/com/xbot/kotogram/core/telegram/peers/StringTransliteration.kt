package com.xbot.kotogram.core.telegram.peers

internal interface StringTransliteration {
    fun stripCombiningMarks(string: String): String

    fun toLatin(string: String): String
}
