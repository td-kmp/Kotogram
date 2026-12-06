package com.xbot.kotogram.feature.auth.impl.extensions

import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.StringResource
import com.xbot.kotogram.core.resources.login_floodwait
import com.xbot.kotogram.core.resources.password_hash_invalid
import com.xbot.kotogram.core.resources.unknownerror
import com.xbot.kotogram.core.telegram.auth.AuthorizationPasswordVerificationError

internal fun AuthorizationPasswordVerificationError.localizedMessage(): StringResource = when (this) {
    AuthorizationPasswordVerificationError.LimitExceeded -> StringResource.Text(Res.string.login_floodwait)
    AuthorizationPasswordVerificationError.InvalidPassword -> StringResource.Text(Res.string.password_hash_invalid)
    is AuthorizationPasswordVerificationError.Generic -> StringResource.Text(Res.string.unknownerror)
}
