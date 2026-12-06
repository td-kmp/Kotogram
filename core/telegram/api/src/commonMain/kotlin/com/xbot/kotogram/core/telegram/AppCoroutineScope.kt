package com.xbot.kotogram.core.telegram

import org.koin.core.qualifier.Qualifier
import org.koin.core.qualifier.named

val AppCoroutineScope: Qualifier = named("appCoroutineScope")
