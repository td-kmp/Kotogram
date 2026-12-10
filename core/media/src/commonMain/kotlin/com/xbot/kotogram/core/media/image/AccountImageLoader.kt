package com.xbot.kotogram.core.media.image

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import com.xbot.kotogram.core.telegram.resources.FileRepository

// Adapted from PhotoResources over an account's MediaBox: one loader per account, one memory cache for every account.
class AccountImageLoader(
    platformContext: PlatformContext,
    private val memoryCache: MemoryCache,
    private val keyPrefix: String,
    files: FileRepository,
    source: TdlibFileSource,
) : AutoCloseable {
    val imageLoader: ImageLoader = ImageLoader.Builder(platformContext)
        .memoryCache(memoryCache)
        .diskCache(null as DiskCache?)
        .components {
            add(PhotoSizeMapper())
            add(TdlibFileKeyer(keyPrefix))
            add(TdlibFileFetcher.Factory(files, source))
        }
        .build()

    // Workaround: shutdown() would clear the cache every account shares; Coil holds the loader's callbacks weakly.
    override fun close() {
        memoryCache.keys.filter { it.key.startsWith(keyPrefix) }.forEach(memoryCache::remove)
    }
}
