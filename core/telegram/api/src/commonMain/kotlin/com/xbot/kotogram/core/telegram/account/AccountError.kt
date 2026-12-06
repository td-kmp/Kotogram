package com.xbot.kotogram.core.telegram.account

sealed interface AccountError {
    data object LimitReached : AccountError

    data object NotFound : AccountError
}
