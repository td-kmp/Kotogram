package com.xbot.kotogram.core.telegram.notices

data class FreezeState(
    val isFrozen: Boolean = false,
    val freezingDate: Int = 0,
    val deletionDate: Int = 0,
    val appealLink: String = "",
)
