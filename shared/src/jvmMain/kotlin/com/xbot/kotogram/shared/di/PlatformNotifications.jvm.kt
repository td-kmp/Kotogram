package com.xbot.kotogram.shared.di

import com.xbot.kotogram.core.telegram.AppCoroutineScope
import com.xbot.kotogram.shared.notifications.DesktopNotifications
import com.xbot.kotogram.shared.notifications.NotificationContents
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformNotificationsModule: Module = module {
    single { NotificationContents(localizations = get()) }
    single(createdAtStart = true) {
        DesktopNotifications(
            appScope = get(AppCoroutineScope),
            context = get(),
            settings = get(),
            contents = get(),
            bindings = get(),
        )
    }
}
