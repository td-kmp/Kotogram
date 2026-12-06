package com.xbot.kotogram.shared.di

import com.xbot.kotogram.core.telegram.AppCoroutineScope
import com.xbot.kotogram.shared.background.IosBackgroundTasks
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformBackgroundModule: Module = module {
    single(createdAtStart = true) {
        IosBackgroundTasks(appScope = get(AppCoroutineScope), wakeupManager = get(), localizations = get())
    }
}
