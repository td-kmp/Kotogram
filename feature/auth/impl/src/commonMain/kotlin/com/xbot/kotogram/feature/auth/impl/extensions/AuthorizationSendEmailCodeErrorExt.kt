package com.xbot.kotogram.feature.auth.impl.extensions

import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.StringResource
import com.xbot.kotogram.core.resources.authemailsetup_erroremailnotallowed
import com.xbot.kotogram.core.resources.email_invalidemailerror
import com.xbot.kotogram.core.resources.login_floodwait
import com.xbot.kotogram.core.resources.phone_code_expired
import com.xbot.kotogram.core.resources.unknownerror
import com.xbot.kotogram.core.telegram.auth.AuthorizationSendEmailCodeError

internal fun AuthorizationSendEmailCodeError.localizedMessage(): StringResource = when (this) {
    AuthorizationSendEmailCodeError.LimitExceeded -> StringResource.Text(Res.string.login_floodwait)

    AuthorizationSendEmailCodeError.CodeExpired -> StringResource.Text(Res.string.phone_code_expired)

    AuthorizationSendEmailCodeError.InvalidEmail -> StringResource.Text(Res.string.email_invalidemailerror)

    AuthorizationSendEmailCodeError.EmailNotAllowed -> StringResource.Text(
        Res.string.authemailsetup_erroremailnotallowed,
    )

    is AuthorizationSendEmailCodeError.Generic -> StringResource.Text(Res.string.unknownerror)
}
