package com.xbot.kotogram.feature.auth.impl.extensions

import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.StringResource
import com.xbot.kotogram.core.resources.login_floodwait
import com.xbot.kotogram.core.resources.phone_code_invalid
import com.xbot.kotogram.core.resources.twostepauth_recoverycodeexpired
import com.xbot.kotogram.core.resources.unknownerror
import com.xbot.kotogram.core.telegram.auth.PasswordRecoveryError

internal fun PasswordRecoveryError.localizedMessage(): StringResource = when (this) {
    PasswordRecoveryError.InvalidCode -> StringResource.Text(Res.string.phone_code_invalid)
    PasswordRecoveryError.LimitExceeded -> StringResource.Text(Res.string.login_floodwait)
    PasswordRecoveryError.Expired -> StringResource.Text(Res.string.twostepauth_recoverycodeexpired)
    is PasswordRecoveryError.Generic -> StringResource.Text(Res.string.unknownerror)
}
