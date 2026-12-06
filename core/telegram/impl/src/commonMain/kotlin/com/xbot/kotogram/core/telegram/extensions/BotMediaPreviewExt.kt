package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.BotMediaPreview
import io.xbot.tdlib.api.StoryContentPhoto
import io.xbot.tdlib.api.StoryContentVideo

// Adapted from TDLib's BotInfoManager, which names a preview by any file of its media (get_fake_input_media).
internal fun BotMediaPreview.hasFile(fileId: Int): Boolean = when (val content = content) {
    is StoryContentPhoto -> content.photo.sizes.any { it.photo.id == fileId }
    is StoryContentVideo -> content.video.video.id == fileId || content.alternativeVideo?.video?.id == fileId
    else -> false
}
