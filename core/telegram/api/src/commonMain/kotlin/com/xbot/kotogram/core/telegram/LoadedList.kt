package com.xbot.kotogram.core.telegram

data class LoadedList<out T>(
    val items: List<T> = [],
    val totalCount: Int? = null,
    val isComplete: Boolean = false,
    val isLoading: Boolean = false,
    val error: TelegramError? = null,
)
