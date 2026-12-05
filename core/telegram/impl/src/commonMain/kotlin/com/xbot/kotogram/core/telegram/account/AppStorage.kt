package com.xbot.kotogram.core.telegram.account

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

class AppStorage internal constructor(
    val tdlibDirectory: String,
    val preferences: DataStore<Preferences>,
)
