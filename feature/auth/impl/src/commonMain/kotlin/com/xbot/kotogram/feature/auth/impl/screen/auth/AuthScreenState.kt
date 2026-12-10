package com.xbot.kotogram.feature.auth.impl.screen.auth

import com.xbot.kotogram.feature.auth.api.AuthStep
import com.xbot.kotogram.feature.auth.impl.model.LoginFlow
import com.xbot.kotogram.feature.auth.impl.model.LoginMethod

internal data class AuthScreenState(
    val flow: LoginFlow,
    val method: LoginMethod,
    val step: AuthStep? = null,
    val isStepHidden: Boolean = false,
    val firstStep: AuthStep? = null,
    val hasLeftFirstStep: Boolean = false,
) {
    val entry: AuthStep
        get() = if (method == LoginMethod.QrCode && step == null) AuthStep.QrCode else AuthStep.PhoneNumber

    val backStack: List<AuthStep>
        get() = listOfNotNull(entry, step.takeUnless { isStepHidden })

    val canUseQr: Boolean get() = flow == QrCodeFirst
}
