package com.xbot.kotogram.core.telegram.extensions

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.core.scope.Scope
import kotlin.time.Duration.Companion.seconds

// Workaround: a screen still on display reads its scope until its next frame, and a closed scope throws.
internal fun Scope.closeAfterScreens(appScope: CoroutineScope) {
    appScope.launch {
        delay(1.seconds)
        close()
    }
}
