package com.xbot.kotogram.feature.language.data.di

import com.xbot.kotogram.core.telegram.AppCoroutineScope
import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.account.AppStorage
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibOptions
import com.xbot.kotogram.core.telegram.account.UnauthorizedAccountScope
import com.xbot.kotogram.feature.language.data.account.LanguageOptions
import com.xbot.kotogram.feature.language.data.account.LanguagePackUpdates
import com.xbot.kotogram.feature.language.data.account.SuggestedLanguagePack
import com.xbot.kotogram.feature.language.data.repository.DefaultLanguageRepository
import com.xbot.kotogram.feature.language.data.repository.DefaultLanguageSuggestionRepository
import com.xbot.kotogram.feature.language.data.store.ChosenLanguageStore
import com.xbot.kotogram.feature.language.data.store.DataStoreChosenLanguageStore
import com.xbot.kotogram.feature.language.domain.repository.LanguageRepository
import com.xbot.kotogram.feature.language.domain.repository.LanguageSuggestionRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.bind
import org.koin.dsl.module

val languageDataModule = module {
    single<ChosenLanguageStore> { DataStoreChosenLanguageStore(get<AppStorage>().preferences) }
    single {
        DefaultLanguageRepository(
            appScope = get(AppCoroutineScope),
            client = get(),
            store = get(),
            platform = platformLanguage(),
        )
    } bind LanguageRepository::class
    scope(AccountScope) {
        scopedOf(::LanguageOptions) { bind<TdlibOptions>() }
        scopedOf(::LanguagePackUpdates) { bind<ManagedOperation>() }
    }
    scope(UnauthorizedAccountScope) {
        scopedOf(::SuggestedLanguagePack) { bind<ManagedOperation>() }
        scopedOf(::DefaultLanguageSuggestionRepository) { bind<LanguageSuggestionRepository>() }
    }
}
