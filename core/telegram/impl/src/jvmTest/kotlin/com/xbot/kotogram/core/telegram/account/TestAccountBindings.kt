package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.di.AccountScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides

@ContributesTo(AccountScope::class)
@BindingContainer
internal object TestAccountBindings {
    @Provides
    @IntoSet
    fun testOptions(options: TestOptions): TdlibOptions = options
}
