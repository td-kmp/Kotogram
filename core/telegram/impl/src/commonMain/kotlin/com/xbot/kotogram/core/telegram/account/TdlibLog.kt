package com.xbot.kotogram.core.telegram.account

import co.touchlab.kermit.Logger
import io.xbot.tdlib.TdLib
import io.xbot.tdlib.api.LogStreamEmpty
import io.xbot.tdlib.api.SetLogStream
import io.xbot.tdlib.api.SetLogVerbosityLevel
import io.xbot.tdlib.api.toTdJson

internal suspend fun TdLib.routeLogToKermit(verbosity: Int) {
    val logger = Logger.withTag("TDLib")
    execute(SetLogStream(logStream = LogStreamEmpty).toTdJson())
    execute(SetLogVerbosityLevel(newVerbosityLevel = verbosity).toTdJson())
    // Workaround: TDLib's threads must not call it back, and it aborts right after a level 0 message.
    setLogMessageHandler(verbosity) { level, message ->
        when (level) {
            FATAL -> logger.a(message)
            ERROR -> logger.e(message)
            WARNING -> logger.w(message)
            INFO -> logger.i(message)
            DEBUG -> logger.d(message)
            else -> logger.v(message)
        }
    }
}

private const val FATAL = 0
private const val ERROR = 1
private const val WARNING = 2
private const val INFO = 3
private const val DEBUG = 4
