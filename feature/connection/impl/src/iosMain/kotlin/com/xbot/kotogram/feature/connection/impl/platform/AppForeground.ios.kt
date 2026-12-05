package com.xbot.kotogram.feature.connection.impl.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNotificationName
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationState
import platform.UIKit.UIApplicationWillResignActiveNotification

@Composable
internal actual fun rememberAppForeground(): State<Boolean> {
    val active = remember {
        mutableStateOf(UIApplication.sharedApplication.applicationState == UIApplicationState.UIApplicationStateActive)
    }
    DisposableEffect(Unit) {
        val center = NSNotificationCenter.defaultCenter
        fun observe(
            name: NSNotificationName,
            isActive: Boolean,
        ) = center.addObserverForName(name, null, NSOperationQueue.mainQueue) { active.value = isActive }
        val observers = [
            observe(UIApplicationDidBecomeActiveNotification, true),
            observe(UIApplicationWillResignActiveNotification, false),
            observe(UIApplicationDidEnterBackgroundNotification, false),
        ]
        onDispose { observers.forEach(center::removeObserver) }
    }
    return active
}
