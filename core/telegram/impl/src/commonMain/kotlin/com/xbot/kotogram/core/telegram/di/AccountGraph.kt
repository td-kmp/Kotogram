@file:OptIn(ExperimentalMetroApi::class)

package com.xbot.kotogram.core.telegram.di

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.account.AccountStartup
import com.xbot.kotogram.core.telegram.account.SelfUserOptions
import com.xbot.kotogram.core.telegram.notifications.NotificationRepository
import com.xbot.kotogram.core.telegram.peers.PeerRepository
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.CloseableGraph
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.ExperimentalMetroApi
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.OnGraphClose
import dev.zacsweers.metro.OnGraphInit
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

@GraphExtension(AccountScope::class)
interface AccountGraph :
    CloseableGraph,
    ViewModelGraph {
    val id: AccountRecordId
    val client: TdClient
    val store: AccountStore
    val selfUserOptions: SelfUserOptions
    val notifications: NotificationRepository
    val peers: PeerRepository

    @ForScope(AccountScope::class)
    val coroutineScope: CoroutineScope

    @Provides
    @SingleIn(AccountScope::class)
    @ForScope(AccountScope::class)
    fun provideCoroutineScope(
        @ForScope(AppScope::class) appScope: CoroutineScope,
        id: AccountRecordId,
        bindings: ApplicationBindings,
    ): CoroutineScope {
        val failures = CoroutineExceptionHandler { _, error ->
            Logger.e(error) { "Account ${id.value} failed" }
            if (bindings.isDebuggable) throw error
        }
        return CoroutineScope(
            appScope.coroutineContext + SupervisorJob(appScope.coroutineContext[Job]) +
                CoroutineName("account-${id.value}") + failures,
        )
    }

    @OnGraphInit
    fun start(startup: AccountStartup) = startup.start()

    @OnGraphClose
    fun cancelCoroutines(@ForScope(AccountScope::class) coroutineScope: CoroutineScope) = coroutineScope.cancel()

    @ContributesTo(AppScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        fun create(
            @Provides id: AccountRecordId,
            @Provides client: TdClient,
        ): AccountGraph
    }
}
