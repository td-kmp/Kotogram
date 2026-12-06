package com.xbot.kotogram.feature.auth.impl.screen.emailcode

import com.xbot.kotogram.core.resources.StringResource

internal data class EmailCodeScreenState(
    val emailPattern: String = "",
    val codeLength: Int = 0,
    val isSubmitting: Boolean = false,
    val error: StringResource? = null,
)
