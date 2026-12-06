package com.xbot.kotogram.feature.auth.impl.screen.emailaddress

import com.xbot.kotogram.core.resources.StringResource

internal data class EmailAddressScreenState(
    val isSubmitting: Boolean = false,
    val error: StringResource? = null,
)
