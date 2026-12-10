package com.xbot.kotogram.core.telegram.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.account.AppClient
import com.xbot.kotogram.core.telegram.network.DefaultProxyRepository
import com.xbot.kotogram.core.telegram.network.ProxyRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope

@ContributesTo(AppScope::class)
@BindingContainer
object NetworkBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun defaultProxyRepository(
        @ForScope(AppScope::class) appScope: CoroutineScope,
        preferences: DataStore<Preferences>,
        appClient: AppClient,
        bindings: ApplicationBindings,
        @ProxiesSupported areProxiesSupported: Boolean,
    ): DefaultProxyRepository = DefaultProxyRepository(
        appScope = appScope,
        preferences = preferences,
        appClient = appClient,
        areProxiesSupported = areProxiesSupported,
        webProxyCarrierHost = bindings.webProxyCarrierHost,
    )

    @Provides
    fun proxyRepository(repository: DefaultProxyRepository): ProxyRepository = repository
}
