package com.xbot.kotogram.feature.auth.impl.extensions

import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.StringResource
import com.xbot.kotogram.core.resources.email_invalidemailerror
import com.xbot.kotogram.core.resources.login_floodwait
import com.xbot.kotogram.core.resources.phone_code_expired
import com.xbot.kotogram.core.resources.phone_code_invalid
import com.xbot.kotogram.core.resources.unknownerror
import com.xbot.kotogram.core.telegram.auth.AuthorizationCodeVerificationError

internal fun AuthorizationCodeVerificationError.localizedMessage(): StringResource = when (this) {
    AuthorizationCodeVerificationError.InvalidCode -> StringResource.Text(Res.string.phone_code_invalid)
    AuthorizationCodeVerificationError.LimitExceeded -> StringResource.Text(Res.string.login_floodwait)
    AuthorizationCodeVerificationError.CodeExpired -> StringResource.Text(Res.string.phone_code_expired)
    AuthorizationCodeVerificationError.InvalidEmailToken -> StringResource.Text(Res.string.unknownerror)
    AuthorizationCodeVerificationError.InvalidEmailAddress -> StringResource.Text(Res.string.email_invalidemailerror)
    is AuthorizationCodeVerificationError.Generic -> StringResource.Text(Res.string.unknownerror)
}
