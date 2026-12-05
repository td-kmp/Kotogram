package com.xbot.kotogram.core.telegram.extensions

import android.os.LocaleList
import java.util.Locale

internal fun LocaleList.toList(): List<Locale> = List(size()) { get(it) }
