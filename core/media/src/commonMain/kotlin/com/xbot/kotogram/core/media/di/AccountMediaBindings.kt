package com.xbot.kotogram.core.media.di

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.memory.MemoryCache
import com.xbot.kotogram.core.media.image.AccountImageLoader
import com.xbot.kotogram.core.media.image.TdlibFileSource
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.resources.FileRepository
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

@ContributesTo(AccountScope::class)
@BindingContainer
object AccountMediaBindings {
    @Provides
    @SingleIn(AccountScope::class)
    fun accountImageLoader(
        context: PlatformContext,
        memoryCache: MemoryCache,
        accountId: AccountRecordId,
        files: FileRepository,
        source: TdlibFileSource,
    ): AccountImageLoader =
        AccountImageLoader(context, memoryCache, keyPrefix = "account-${accountId.value}_", files, source)

    @Provides
    @SingleIn(AccountScope::class)
    fun imageLoader(loader: AccountImageLoader): ImageLoader = loader.imageLoader
}
