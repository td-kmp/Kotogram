package com.xbot.kotogram.shared.di

import com.xbot.kotogram.core.telegram.AppCoroutineScope
import com.xbot.kotogram.shared.background.AndroidBackgroundTasks
import com.xbot.kotogram.shared.background.BackgroundNotifications
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformBackgroundModule: Module = module {
    single { BackgroundNotifications(context = androidContext(), localizations = get()) }
    single(createdAtStart = true) {
        AndroidBackgroundTasks(context = androidContext(), appScope = get(AppCoroutineScope), wakeupManager = get())
    }
}
