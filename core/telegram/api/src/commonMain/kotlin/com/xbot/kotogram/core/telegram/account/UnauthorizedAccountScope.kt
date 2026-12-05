package com.xbot.kotogram.core.telegram.account

import org.koin.core.qualifier.Qualifier
import org.koin.core.qualifier.named

val UnauthorizedAccountScope: Qualifier = named("unauthorizedAccount")
