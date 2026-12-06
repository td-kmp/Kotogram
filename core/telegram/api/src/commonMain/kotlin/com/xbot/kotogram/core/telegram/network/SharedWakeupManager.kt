package com.xbot.kotogram.core.telegram.network

import kotlinx.coroutines.flow.StateFlow

// Adapted from TelegramUI's SharedWakeupManager: what the app shell keeps running when the app leaves the screen.
interface SharedWakeupManager {
    val backgroundWork: StateFlow<BackgroundWork>

    fun backgroundTimeBegan()

    suspend fun cancelTransfers()
}
