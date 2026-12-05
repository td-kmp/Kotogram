package com.xbot.kotogram.core.telegram.messages

internal data class PendingUpload(
    val fileId: Int,
    val progress: Float,
)
