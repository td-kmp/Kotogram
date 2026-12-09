package com.xbot.kotogram.feature.auth.impl.di

import com.xbot.kotogram.feature.auth.impl.model.LoginFlow
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides

@ContributesTo(AppScope::class)
@BindingContainer
object AndroidAuthBindings {
    @Provides
    fun loginFlow(): LoginFlow = LoginFlow.PhoneNumberOnly
}
