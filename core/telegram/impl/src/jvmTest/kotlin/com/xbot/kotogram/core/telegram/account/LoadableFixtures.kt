package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.Loadable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal fun <T> Flow<Loadable<T>>.values(): Flow<T?> = map { it.value }
