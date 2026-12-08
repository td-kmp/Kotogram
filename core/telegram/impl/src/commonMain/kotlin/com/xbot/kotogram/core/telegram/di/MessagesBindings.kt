package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.StorageCipher
import com.xbot.kotogram.core.telegram.messages.AppSecureStorage
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope

@ContributesTo(AppScope::class)
@BindingContainer
object MessagesBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun appSecureStorage(
        cipher: StorageCipher,
        @TelegramDataDirectory dataDirectory: String,
        @ForScope(AppScope::class) appScope: CoroutineScope,
    ): AppSecureStorage = AppSecureStorage(cipher, platformSecureStorageLocation(dataDirectory), appScope)
}
