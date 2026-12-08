package com.xbot.kotogram.core.telegram

sealed interface Loadable<out T> {
    val value: T?

    data object Loading : Loadable<Nothing> {
        override val value: Nothing? get() = null
    }

    data class Loaded<out T>(
        override val value: T,
    ) : Loadable<T>

    data class Failed<out T>(
        val error: TelegramError,
        override val value: T?,
    ) : Loadable<T>
}
