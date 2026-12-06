package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.StoryContent
import io.xbot.tdlib.api.StoryContentPhoto
import io.xbot.tdlib.api.StoryContentVideo

internal fun StoryContent.uploadedFile(): File? = when (this) {
    is StoryContentPhoto -> photo.sizes.maxByOrNull { it.width * it.height }?.photo
    is StoryContentVideo -> video.video
    else -> null
}
