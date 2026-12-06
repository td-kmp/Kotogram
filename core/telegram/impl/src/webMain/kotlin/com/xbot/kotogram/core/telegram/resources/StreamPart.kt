package com.xbot.kotogram.core.telegram.resources

internal class StreamPart(
    val data: ByteArray,
    val start: Long,
    val end: Long,
    val size: Long,
)
