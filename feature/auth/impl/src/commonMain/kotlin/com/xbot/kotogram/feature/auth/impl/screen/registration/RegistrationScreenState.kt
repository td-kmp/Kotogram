package com.xbot.kotogram.feature.auth.impl.screen.registration

import com.xbot.kotogram.core.resources.StringResource

internal data class RegistrationScreenState(
    val termsOfService: String = "",
    val isTermsVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: StringResource? = null,
)
