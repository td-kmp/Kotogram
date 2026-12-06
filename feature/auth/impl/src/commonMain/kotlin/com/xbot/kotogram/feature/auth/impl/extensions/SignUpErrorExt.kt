package com.xbot.kotogram.feature.auth.impl.extensions

import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.StringResource
import com.xbot.kotogram.core.resources.login_floodwait
import com.xbot.kotogram.core.resources.login_invalidfirstnameerror
import com.xbot.kotogram.core.resources.login_invalidlastnameerror
import com.xbot.kotogram.core.resources.phone_code_expired
import com.xbot.kotogram.core.resources.unknownerror
import com.xbot.kotogram.core.telegram.auth.SignUpError

internal fun SignUpError.localizedMessage(): StringResource = when (this) {
    SignUpError.LimitExceeded -> StringResource.Text(Res.string.login_floodwait)
    SignUpError.CodeExpired -> StringResource.Text(Res.string.phone_code_expired)
    SignUpError.InvalidFirstName -> StringResource.Text(Res.string.login_invalidfirstnameerror)
    SignUpError.InvalidLastName -> StringResource.Text(Res.string.login_invalidlastnameerror)
    is SignUpError.Generic -> StringResource.Text(Res.string.unknownerror)
}
