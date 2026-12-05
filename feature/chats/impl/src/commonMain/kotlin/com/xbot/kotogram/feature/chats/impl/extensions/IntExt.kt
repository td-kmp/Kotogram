package com.xbot.kotogram.feature.chats.impl.extensions

import androidx.compose.runtime.Composable
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.messagetimer_shortdays
import com.xbot.kotogram.core.resources.messagetimer_shorthours
import com.xbot.kotogram.core.resources.messagetimer_shortminutes
import com.xbot.kotogram.core.resources.messagetimer_shortmonths
import com.xbot.kotogram.core.resources.messagetimer_shortseconds
import com.xbot.kotogram.core.resources.messagetimer_shortweeks
import com.xbot.kotogram.core.resources.stringResource

@Composable
internal fun Int.shortTimerString(): String {
    val seconds = this
    return when {
        seconds >= MONTH -> stringResource(Res.string.messagetimer_shortmonths, (seconds / MONTH).toString())
        seconds >= WEEK -> stringResource(Res.string.messagetimer_shortweeks, (seconds / WEEK).toString())
        seconds >= DAY -> stringResource(Res.string.messagetimer_shortdays, (seconds / DAY).toString())
        seconds >= HOUR -> stringResource(Res.string.messagetimer_shorthours, (seconds / HOUR).toString())
        seconds >= MINUTE -> stringResource(Res.string.messagetimer_shortminutes, (seconds / MINUTE).toString())
        else -> stringResource(Res.string.messagetimer_shortseconds, seconds.toString())
    }
}

private const val MINUTE = 60
private const val HOUR = 3_600
private const val DAY = 86_400
private const val WEEK = 604_800
private const val MONTH = 2_592_000
