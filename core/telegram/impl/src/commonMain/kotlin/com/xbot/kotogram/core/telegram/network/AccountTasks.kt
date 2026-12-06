package com.xbot.kotogram.core.telegram.network

import com.xbot.kotogram.core.telegram.store.MessageKey

// Adapted from TelegramUI's SharedWakeupManager.AccountTasks: what one account still has to do.
internal data class AccountTasks(
    val pendingMessageCount: Int = 0,
    val pendingMediaUploads: Map<MessageKey, Float> = emptyMap(),
    val activeDownloadCount: Int = 0,
    val downloadedSize: Long = 0,
    val downloadTotalSize: Long = 0,
)
