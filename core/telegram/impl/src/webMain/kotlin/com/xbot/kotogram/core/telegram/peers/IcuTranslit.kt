@file:JsModule("icu-translit")

package com.xbot.kotogram.core.telegram.peers

@JsName("stripCombiningMarks")
internal external fun icuStripCombiningMarks(text: String): String

@JsName("toLatin")
internal external fun icuToLatin(text: String): String
