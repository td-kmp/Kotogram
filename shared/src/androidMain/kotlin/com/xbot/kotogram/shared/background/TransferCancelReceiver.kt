package com.xbot.kotogram.shared.background

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.xbot.kotogram.core.telegram.AppCoroutineScope
import com.xbot.kotogram.core.telegram.network.SharedWakeupManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

// Adapted from TelegramUI's SharedWakeupManager: a person's cancel deletes the uploads, here from the notification.
internal class TransferCancelReceiver :
    BroadcastReceiver(),
    KoinComponent {
    private val wakeupManager: SharedWakeupManager by inject()
    private val appScope: CoroutineScope by inject(AppCoroutineScope)

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val result = goAsync()
        appScope.launch {
            try {
                wakeupManager.cancelTransfers()
            } finally {
                result.finish()
            }
        }
    }
}
