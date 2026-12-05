package com.xbot.kotogram.core.telegram.network

// Adapted from TelegramUI's SharedWakeupManager.checkTasks: the background time every account's tasks need.
sealed interface BackgroundWork {
    data object None : BackgroundWork

    data class Messages(
        val count: Int,
    ) : BackgroundWork

    data class Transfers(
        val uploadCount: Int,
        val downloadCount: Int,
        val progress: Float,
    ) : BackgroundWork
}
