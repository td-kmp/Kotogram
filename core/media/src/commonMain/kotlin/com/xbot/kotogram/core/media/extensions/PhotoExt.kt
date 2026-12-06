package com.xbot.kotogram.core.media.extensions

import io.xbot.tdlib.api.Photo
import io.xbot.tdlib.api.PhotoSize

fun Photo.fitting(
    width: Int,
    height: Int,
): PhotoSize? = sizes.sortedBy { it.width * it.height }.let { sorted ->
    sorted.firstOrNull { it.width >= width && it.height >= height } ?: sorted.lastOrNull()
}

// Adapted from PhotoResources' chatMessagePhotoDatas: the blurred mini thumbnail first, else the smallest size.
fun Photo.thumbnail(): Any? = minithumbnail?.data ?: sizes.minByOrNull { it.width * it.height }?.photo
