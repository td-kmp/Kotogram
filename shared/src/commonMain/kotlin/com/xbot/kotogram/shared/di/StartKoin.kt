package com.xbot.kotogram.shared.di

import co.touchlab.kermit.Logger
import co.touchlab.kermit.koin.KermitKoinLogger
import com.xbot.kotogram.core.media.di.mediaModule
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.account.SharedAccountContext
import com.xbot.kotogram.core.telegram.di.AccountGraph
import com.xbot.kotogram.core.telegram.di.telegramImplModule
import com.xbot.kotogram.feature.auth.impl.di.authImplModule
import com.xbot.kotogram.feature.chats.impl.di.chatsImplModule
import com.xbot.kotogram.feature.settings.impl.di.settingsImplModule
import dev.zacsweers.metro.asContribution
import dev.zacsweers.metro.createGraph
import org.koin.core.context.startKoin
import org.koin.dsl.KoinConfiguration
import org.koin.dsl.includes
import org.koin.dsl.module
import org.koin.mp.KoinPlatform

fun initKoin(
    applicationBindings: ApplicationBindings,
    config: KoinConfiguration? = null,
) {
    val appGraph = createGraph<AppGraph>()
    val koin = startKoin {
        logger(KermitKoinLogger(Logger.withTag("Koin")))
        modules(
            module {
                single { applicationBindings }
                single<AccountGraph.Factory> { appGraph.asContribution() }
            },
            telegramImplModule,
            authImplModule,
            chatsImplModule,
            settingsImplModule,
            mediaModule,
            platformBackgroundModule,
            platformNotificationsModule,
        )
        includes(config)
    }.koin
    koin.get<SharedAccountContext>().start()
}

suspend fun closeAccounts() {
    KoinPlatform.getKoin().get<SharedAccountContext>().closeAll()
}
