package com.xbot.kotogram.core.telegram.resources

// Adapted from Postbox's MediaResourceStatus; a file being uploaded counts as fetching.
sealed interface MediaResourceStatus {
    data class Remote(
        val progress: Float,
    ) : MediaResourceStatus

    data object Local : MediaResourceStatus

    data class Fetching(
        val isActive: Boolean,
        val progress: Float,
    ) : MediaResourceStatus

    data class Paused(
        val progress: Float,
    ) : MediaResourceStatus
}
