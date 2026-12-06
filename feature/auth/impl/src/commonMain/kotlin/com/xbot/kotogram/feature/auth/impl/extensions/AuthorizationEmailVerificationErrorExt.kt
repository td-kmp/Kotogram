package com.xbot.kotogram.feature.auth.impl.extensions

import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.StringResource
import com.xbot.kotogram.core.resources.authemailsetup_erroremailnotallowed
import com.xbot.kotogram.core.resources.login_floodwait
import com.xbot.kotogram.core.resources.phone_code_invalid
import com.xbot.kotogram.core.resources.twostepauth_emailcodeexpired
import com.xbot.kotogram.core.resources.unknownerror
import com.xbot.kotogram.core.telegram.auth.AuthorizationEmailVerificationError

internal fun AuthorizationEmailVerificationError.localizedMessage(): StringResource = when (this) {
    AuthorizationEmailVerificationError.LimitExceeded -> StringResource.Text(Res.string.login_floodwait)

    AuthorizationEmailVerificationError.CodeExpired -> StringResource.Text(Res.string.twostepauth_emailcodeexpired)

    AuthorizationEmailVerificationError.InvalidCode -> StringResource.Text(Res.string.phone_code_invalid)

    AuthorizationEmailVerificationError.InvalidEmailToken -> StringResource.Text(Res.string.unknownerror)

    AuthorizationEmailVerificationError.EmailNotAllowed -> StringResource.Text(
        Res.string.authemailsetup_erroremailnotallowed,
    )

    is AuthorizationEmailVerificationError.Generic -> StringResource.Text(Res.string.unknownerror)
}
