package com.xbot.kotogram.shared

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import platform.Foundation.NSNotificationCenter
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationState

// Adapted from Telegram for iOS's AppDelegate: in the foreground from becoming active until entering the background.
internal fun applicationInForeground(): Flow<Boolean> = callbackFlow {
    val center = NSNotificationCenter.defaultCenter
    val observers = listOf(
        center.addObserverForName(UIApplicationDidBecomeActiveNotification, null, null) { trySend(true) },
        center.addObserverForName(UIApplicationDidEnterBackgroundNotification, null, null) { trySend(false) },
    )
    trySend(UIApplication.sharedApplication.applicationState != UIApplicationState.UIApplicationStateBackground)
    awaitClose { observers.forEach(center::removeObserver) }
}.flowOn(Dispatchers.Main)
