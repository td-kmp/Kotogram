package com.xbot.kotogram.feature.auth.impl.extensions

import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.StringResource
import com.xbot.kotogram.core.resources.login_floodwait
import com.xbot.kotogram.core.resources.unknownerror
import com.xbot.kotogram.core.telegram.auth.RequestTwoStepVerificationPasswordRecoveryCodeError

internal fun RequestTwoStepVerificationPasswordRecoveryCodeError.localizedMessage(): StringResource = when (this) {
    RequestTwoStepVerificationPasswordRecoveryCodeError.LimitExceeded -> StringResource.Text(Res.string.login_floodwait)
    is RequestTwoStepVerificationPasswordRecoveryCodeError.Generic -> StringResource.Text(Res.string.unknownerror)
}
