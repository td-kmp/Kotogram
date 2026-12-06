package com.xbot.kotogram.feature.auth.impl.screen.code

import com.xbot.kotogram.core.resources.StringResource
import io.xbot.tdlib.api.AuthenticationCodeInfo

internal data class CodeScreenState(
    val info: AuthenticationCodeInfo? = null,
    val resendSecondsLeft: Int = 0,
    val isSubmitting: Boolean = false,
    val error: StringResource? = null,
) {
    val canResend: Boolean get() = info?.nextType != null && resendSecondsLeft == 0
}
