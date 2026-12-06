package com.xbot.kotogram.core.telegram.di

import org.koin.dsl.module

val telegramImplModule = module {
    includes(
        accountModule,
        networkModule,
        localizationModule,
        peersModule,
        messagesModule,
        resourcesModule,
        authModule,
        notificationsModule,
        contactsModule,
        privacyModule,
        paymentsModule,
        resolveModule,
        themesModule,
        callsModule,
        noticesModule,
        secureIdModule,
        walletModule,
    )
}
