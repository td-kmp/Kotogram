package com.xbot.kotogram.shared.extensions

import android.content.Context
import com.xbot.kotogram.shared.di.AndroidAppGraph
import com.xbot.kotogram.shared.di.AppGraphOwner

internal val Context.appGraph: AndroidAppGraph
    get() = (applicationContext as AppGraphOwner).appGraph
