package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.peers.StringIndexTokenizer
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

@ContributesTo(AppScope::class)
@BindingContainer
object PeersBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun stringIndexTokenizer(): StringIndexTokenizer =
        StringIndexTokenizer(platformStringTransliteration(), platformWordTokenizer())
}
