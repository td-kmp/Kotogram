package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.AppCoroutineScope
import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.account.AppStorage
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibOptions
import com.xbot.kotogram.core.telegram.account.UnauthorizedAccountScope
import com.xbot.kotogram.core.telegram.localization.ChosenLanguageStore
import com.xbot.kotogram.core.telegram.localization.CountryRepository
import com.xbot.kotogram.core.telegram.localization.DataStoreChosenLanguageStore
import com.xbot.kotogram.core.telegram.localization.DataStoreSuggestedLocalizationStore
import com.xbot.kotogram.core.telegram.localization.DefaultCountryRepository
import com.xbot.kotogram.core.telegram.localization.DefaultLocalizationRepository
import com.xbot.kotogram.core.telegram.localization.DefaultSuggestedLocalizationRepository
import com.xbot.kotogram.core.telegram.localization.LocalizationOptions
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository
import com.xbot.kotogram.core.telegram.localization.ManagedLocalizationUpdates
import com.xbot.kotogram.core.telegram.localization.SuggestedLanguagePack
import com.xbot.kotogram.core.telegram.localization.SuggestedLocalizationRepository
import com.xbot.kotogram.core.telegram.localization.SuggestedLocalizationStore
import com.xbot.kotogram.core.telegram.localization.UnauthorizedSuggestedLocalizationRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.bind
import org.koin.dsl.module

internal val localizationModule = module {
    single<ChosenLanguageStore> { DataStoreChosenLanguageStore(get<AppStorage>().preferences) }
    single<SuggestedLocalizationStore> { DataStoreSuggestedLocalizationStore(get<AppStorage>().preferences) }
    single {
        DefaultLocalizationRepository(
            appScope = get(AppCoroutineScope),
            client = get(),
            store = get(),
            platform = platformLanguage(),
        )
    } bind LocalizationRepository::class
    scope(AccountScope) {
        scopedOf(::LocalizationOptions) { bind<TdlibOptions>() }
        scopedOf(::ManagedLocalizationUpdates) { bind<ManagedOperation>() }
        scopedOf(::SuggestedLanguagePack) { bind<ManagedOperation>() }
        scopedOf(::DefaultSuggestedLocalizationRepository) { bind<SuggestedLocalizationRepository>() }
        scopedOf(::DefaultCountryRepository) { bind<CountryRepository>() }
    }
    scope(UnauthorizedAccountScope) {
        scopedOf(::SuggestedLanguagePack) { bind<ManagedOperation>() }
        scopedOf(::UnauthorizedSuggestedLocalizationRepository) { bind<SuggestedLocalizationRepository>() }
        scopedOf(::DefaultCountryRepository) { bind<CountryRepository>() }
    }
}
