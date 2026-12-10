@file:OptIn(ExperimentalMetroApi::class)

package com.xbot.kotogram.core.media.di

import com.xbot.kotogram.core.media.image.AccountImageLoader
import com.xbot.kotogram.core.telegram.di.AccountScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.ExperimentalMetroApi
import dev.zacsweers.metro.OnGraphClose

@ContributesTo(AccountScope::class)
interface AccountImages {
    @OnGraphClose
    fun closeImages(loader: AccountImageLoader) = loader.close()
}
