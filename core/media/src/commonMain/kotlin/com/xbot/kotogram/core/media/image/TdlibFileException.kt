package com.xbot.kotogram.core.media.image

import com.xbot.kotogram.core.telegram.TelegramError

class TdlibFileException(
    val error: TelegramError,
) : Exception(error.toString())
