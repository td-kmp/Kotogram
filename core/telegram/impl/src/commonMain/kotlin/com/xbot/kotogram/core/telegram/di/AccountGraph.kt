@file:OptIn(ExperimentalMetroApi::class)

package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountLoggedOut
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.account.FutureLoginTokens
import com.xbot.kotogram.core.telegram.account.InstanceOptions
import com.xbot.kotogram.core.telegram.account.ManagedOperation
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
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import io.xbot.tdlib.client.TdClient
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
    val managedOperations: Set<ManagedOperation>
    val instanceOptions: InstanceOptions
    val selfUserOptions: SelfUserOptions
    val accountLoggedOut: AccountLoggedOut
    val futureLoginTokens: FutureLoginTokens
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
    ): CoroutineScope = CoroutineScope(
        appScope.coroutineContext + SupervisorJob(
            appScope.coroutineContext[Job],
        ) + CoroutineName("account-${id.value}"),
    )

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
