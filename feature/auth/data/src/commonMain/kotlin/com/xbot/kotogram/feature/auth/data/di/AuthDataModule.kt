package com.xbot.kotogram.feature.auth.data.di

import com.xbot.kotogram.core.telegram.AppCoroutineScope
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.UnauthorizedAccountScope
import com.xbot.kotogram.feature.auth.data.account.GeneratedPhotos
import com.xbot.kotogram.feature.auth.data.repository.DefaultAuthRepository
import com.xbot.kotogram.feature.auth.data.repository.DefaultCountryRepository
import com.xbot.kotogram.feature.auth.domain.LoginEntry
import com.xbot.kotogram.feature.auth.domain.model.LoginFlow
import com.xbot.kotogram.feature.auth.domain.repository.AuthRepository
import com.xbot.kotogram.feature.auth.domain.repository.CountryRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val authDataModule = module {
    single<LoginFlow> { platformLoginFlow }
    singleOf(::LoginEntry)
    scope(UnauthorizedAccountScope) {
        scoped<AuthRepository> {
            DefaultAuthRepository(
                instance = get(),
                client = get(),
                accounts = get(),
                context = get(),
                appScope = get(AppCoroutineScope),
                photos = get(),
            )
        }
        scopedOf(::DefaultCountryRepository) { bind<CountryRepository>() }
        scopedOf(::GeneratedPhotos) { bind<ManagedOperation>() }
    }
}
