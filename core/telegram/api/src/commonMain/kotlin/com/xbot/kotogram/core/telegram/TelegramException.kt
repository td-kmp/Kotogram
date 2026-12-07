package com.xbot.kotogram.core.telegram

class TelegramException(
    val error: TelegramError,
) : Exception(error.toString())
