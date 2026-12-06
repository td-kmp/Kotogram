package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.resources.MediaResourceStatus
import io.xbot.tdlib.api.File

internal fun File.status(isPaused: Boolean): MediaResourceStatus = when {
    remote.isUploadingActive -> MediaResourceStatus.Fetching(isActive = true, progress = fraction(remote.uploadedSize))

    local.isDownloadingCompleted -> MediaResourceStatus.Local

    local.isDownloadingActive -> MediaResourceStatus.Fetching(
        isActive = true,
        progress = fraction(local.downloadedSize),
    )

    isPaused -> MediaResourceStatus.Paused(progress = fraction(local.downloadedSize))

    else -> MediaResourceStatus.Remote(progress = fraction(local.downloadedSize))
}

internal val File.uploadProgress: Float
    get() = if (remote.isUploadingCompleted) 1f else fraction(remote.uploadedSize)

private fun File.fraction(bytes: Long): Float {
    val total = if (size > 0) size else expectedSize
    return if (total > 0) (bytes.toFloat() / total).coerceIn(0f, 1f) else 0f
}
