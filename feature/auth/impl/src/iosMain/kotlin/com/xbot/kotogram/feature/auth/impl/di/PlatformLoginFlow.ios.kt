package com.xbot.kotogram.feature.auth.impl.di

import com.xbot.kotogram.feature.auth.impl.model.LoginFlow

internal actual val platformLoginFlow: LoginFlow = LoginFlow.PhoneNumberOnly
