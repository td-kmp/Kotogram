package com.xbot.kotogram.core.media.di

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.memory.MemoryCache
import com.xbot.kotogram.core.media.image.AccountImageLoader
import com.xbot.kotogram.core.telegram.account.AccountScope
import org.koin.dsl.module
import org.koin.dsl.onClose

val mediaModule = module {
    single<PlatformContext> { platformContext() }
    single { MemoryCache.Builder().maxSizePercent(get()).build() }
    scope(AccountScope) {
        scoped {
            AccountImageLoader(platformContext = get(), memoryCache = get(), keyPrefix = "${id}_", files = get())
        } onClose { it?.close() }
        scoped<ImageLoader> { get<AccountImageLoader>().imageLoader }
    }
}
