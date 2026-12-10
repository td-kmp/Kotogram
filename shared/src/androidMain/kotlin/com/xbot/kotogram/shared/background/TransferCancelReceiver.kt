package com.xbot.kotogram.shared.background

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.xbot.kotogram.shared.extensions.appGraph
import kotlinx.coroutines.launch

// Adapted from TelegramUI's SharedWakeupManager: a person's cancel deletes the uploads, here from the notification.
internal class TransferCancelReceiver : BroadcastReceiver() {

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val result = goAsync()
        val graph = context.appGraph
        graph.appScope.launch {
            try {
                graph.sharedWakeupManager.cancelTransfers()
            } finally {
                result.finish()
            }
        }
    }
}
