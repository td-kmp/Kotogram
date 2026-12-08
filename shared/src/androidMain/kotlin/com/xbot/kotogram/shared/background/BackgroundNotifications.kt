package com.xbot.kotogram.shared.background

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.StringResource
import com.xbot.kotogram.core.resources.background_sending_messages
import com.xbot.kotogram.core.resources.background_transfers_channel
import com.xbot.kotogram.core.resources.extensions.getString
import com.xbot.kotogram.core.resources.modal_cancel
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository
import com.xbot.kotogram.core.telegram.network.BackgroundWork
import com.xbot.kotogram.shared.extensions.localization
import com.xbot.kotogram.shared.extensions.percent
import com.xbot.kotogram.shared.extensions.title
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

// Adapted from Telegram for Android's VideoEncodingService: an ongoing notification with the upload's progress.
@Inject
@SingleIn(AppScope::class)
class BackgroundNotifications(
    private val context: Context,
    private val localizations: LocalizationRepository,
) {
    suspend fun transfers(work: BackgroundWork.Transfers): Notification {
        val localization = localizations.localization
        val cancel = Notification.Action.Builder(
            Icon.createWithResource(context, android.R.drawable.ic_menu_close_clear_cancel),
            localization.getString(StringResource.Text(Res.string.modal_cancel)),
            PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, TransferCancelReceiver::class.java),
                PendingIntent.FLAG_IMMUTABLE,
            ),
        ).build()
        return builder()
            .setSmallIcon(
                if (work.uploadCount >
                    0
                ) android.R.drawable.stat_sys_upload else android.R.drawable.stat_sys_download,
            )
            .setContentTitle(work.title(localization))
            .setContentText(work.percent)
            .setProgress(PROGRESS_MAX, (work.progress * PROGRESS_MAX).toInt(), false)
            .addAction(cancel)
            .build()
    }

    suspend fun messages(): Notification = builder()
        .setSmallIcon(android.R.drawable.stat_sys_upload)
        .setContentTitle(
            localizations.localization.getString(StringResource.Text(Res.string.background_sending_messages)),
        )
        .build()

    private suspend fun builder(): Notification.Builder {
        val manager = context.getSystemService(NotificationManager::class.java)
        val name = localizations.localization.getString(StringResource.Text(Res.string.background_transfers_channel))
        manager.createNotificationChannel(NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_LOW))
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        return Notification.Builder(context, CHANNEL)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setContentIntent(launch?.let { PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE) })
    }

    companion object {
        const val TRANSFERS_ID = 0x7470
        const val MESSAGES_ID = 0x7471
        private const val CHANNEL = "transfers"
        private const val PROGRESS_MAX = 1000
    }
}
