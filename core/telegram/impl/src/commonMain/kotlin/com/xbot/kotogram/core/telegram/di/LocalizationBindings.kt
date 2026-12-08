package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AppClient
import com.xbot.kotogram.core.telegram.localization.ChosenLanguageStore
import com.xbot.kotogram.core.telegram.localization.DefaultLocalizationRepository
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope

@ContributesTo(AppScope::class)
@BindingContainer
object LocalizationBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun defaultLocalizationRepository(
        @ForScope(AppScope::class) appScope: CoroutineScope,
        client: AppClient,
        store: ChosenLanguageStore,
        context: PlatformContext,
    ): DefaultLocalizationRepository = DefaultLocalizationRepository(appScope, client, store, platformLanguage(context))

    @Provides
    fun localizationRepository(repository: DefaultLocalizationRepository): LocalizationRepository = repository
}
