package com.xbot.kotogram.core.telegram.peers

internal class SegmenterWordTokenizer : WordTokenizer {
    @OptIn(ExperimentalWasmJsInterop::class)
    override fun words(string: String): List<String> {
        val segments = wordSegments(string)
        return List(segments.length) { segments[it].toString() }
    }
}

@Suppress("UnusedParameter")
@OptIn(ExperimentalWasmJsInterop::class)
private fun wordSegments(string: String): JsArray<JsString> = js(
    "Array.from(new Intl.Segmenter(undefined, { granularity: 'word' }).segment(string)).filter(s => s.isWordLike).map(s => s.segment)",
)
