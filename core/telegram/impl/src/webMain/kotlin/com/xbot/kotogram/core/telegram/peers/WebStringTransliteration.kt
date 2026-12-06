package com.xbot.kotogram.core.telegram.peers

internal class WebStringTransliteration : StringTransliteration {
    override fun stripCombiningMarks(string: String): String = stripMarks(string)

    override fun toLatin(string: String): String = string
}

@Suppress("UnusedParameter")
@OptIn(ExperimentalWasmJsInterop::class)
private fun stripMarks(string: String): String = js("string.normalize('NFD').replace(/\\p{Mn}/gu, '').normalize('NFC')")
