package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.AppCoroutineScope
import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.account.AppStorage
import com.xbot.kotogram.core.telegram.account.TdlibOptions
import com.xbot.kotogram.core.telegram.notifications.DefaultInAppNotificationSettingsRepository
import com.xbot.kotogram.core.telegram.notifications.DefaultNotificationRepository
import com.xbot.kotogram.core.telegram.notifications.DefaultPushNotificationRepository
import com.xbot.kotogram.core.telegram.notifications.InAppNotificationSettingsRepository
import com.xbot.kotogram.core.telegram.notifications.NotificationOptions
import com.xbot.kotogram.core.telegram.notifications.NotificationRepository
import com.xbot.kotogram.core.telegram.notifications.PushNotificationRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.bind
import org.koin.dsl.module

internal val notificationsModule = module {
    single(createdAtStart = true) {
        DefaultInAppNotificationSettingsRepository(
            appScope = get(AppCoroutineScope),
            preferences = get<AppStorage>().preferences,
        )
    } bind InAppNotificationSettingsRepository::class
    single<PushNotificationRepository> { DefaultPushNotificationRepository(context = get()) }
    scope(AccountScope) {
        scopedOf(::NotificationOptions) { bind<TdlibOptions>() }
        scopedOf(::DefaultNotificationRepository) { bind<NotificationRepository>() }
    }
}
