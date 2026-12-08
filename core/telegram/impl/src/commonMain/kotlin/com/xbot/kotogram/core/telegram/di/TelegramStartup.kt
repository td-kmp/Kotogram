@file:OptIn(ExperimentalMetroApi::class)

package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.SharedAccountContext
import com.xbot.kotogram.core.telegram.network.DefaultProxyRepository
import com.xbot.kotogram.core.telegram.notifications.DeviceTokenRegistration
import com.xbot.kotogram.core.telegram.notifications.InAppNotificationSettingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.ExperimentalMetroApi
import dev.zacsweers.metro.OnGraphInit

@ContributesTo(AppScope::class)
interface TelegramStartup {
    // Workaround: Metro creates bindings on demand, so these two are asked for here to start with the app.
    @OnGraphInit
    fun startAccounts(
        accounts: SharedAccountContext,
        registration: DeviceTokenRegistration,
        proxies: DefaultProxyRepository,
        notificationSettings: InAppNotificationSettingsRepository,
    ) {
        accounts.start()
        registration.start()
    }
}
