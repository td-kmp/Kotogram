package com.xbot.kotogram.core.telegram.store

// Adapted from Redux Toolkit's listener middleware: an action with the state it found and the state it left.
internal class StoreChange(
    val action: Any,
    val before: AccountState,
    val after: AccountState,
)
