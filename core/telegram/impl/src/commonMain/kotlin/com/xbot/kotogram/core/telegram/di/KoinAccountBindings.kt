package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import io.xbot.tdlib.client.TdClient

// Workaround: until KTG-13 moves the whole account into its graph, Koin still owns the client and the store.
@ContributesTo(AccountScope::class)
@BindingContainer
object KoinAccountBindings {
    @Provides
    fun client(instance: TdlibInstance): TdClient = instance.client

    @Provides
    fun store(instance: TdlibInstance): AccountStore = instance.koinScope.get()
}
