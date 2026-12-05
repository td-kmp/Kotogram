package com.xbot.kotogram.shared.di

import co.touchlab.kermit.Logger
import co.touchlab.kermit.koin.KermitKoinLogger
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.account.SharedAccountContext
import com.xbot.kotogram.core.telegram.di.telegramImplModule
import com.xbot.kotogram.feature.auth.data.di.authDataModule
import com.xbot.kotogram.feature.auth.impl.di.authImplModule
import com.xbot.kotogram.feature.chats.data.di.chatsDataModule
import com.xbot.kotogram.feature.chats.impl.di.chatsImplModule
import com.xbot.kotogram.feature.language.data.di.languageDataModule
import com.xbot.kotogram.feature.language.impl.di.languageImplModule
import com.xbot.kotogram.feature.media.data.di.mediaDataModule
import com.xbot.kotogram.feature.settings.impl.di.settingsImplModule
import org.koin.core.context.startKoin
import org.koin.dsl.KoinConfiguration
import org.koin.dsl.includes
import org.koin.dsl.module
import org.koin.mp.KoinPlatform

fun initKoin(
    applicationBindings: ApplicationBindings,
    config: KoinConfiguration? = null,
) {
    val koin = startKoin {
        logger(KermitKoinLogger(Logger.withTag("Koin")))
        modules(
            module { single { applicationBindings } },
            telegramImplModule,
            authDataModule,
            authImplModule,
            chatsDataModule,
            chatsImplModule,
            settingsImplModule,
            languageDataModule,
            languageImplModule,
            mediaDataModule,
        )
        includes(config)
    }.koin
    koin.get<SharedAccountContext>().start()
}

suspend fun closeAccounts() {
    KoinPlatform.getKoin().get<SharedAccountContext>().closeAll()
}
