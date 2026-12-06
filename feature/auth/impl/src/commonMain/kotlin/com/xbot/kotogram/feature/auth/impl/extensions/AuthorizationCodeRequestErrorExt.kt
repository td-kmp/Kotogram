package com.xbot.kotogram.feature.auth.impl.extensions

import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.StringResource
import com.xbot.kotogram.core.resources.login_floodwait
import com.xbot.kotogram.core.resources.login_new_phonebannederror
import com.xbot.kotogram.core.resources.phone_number_invalid
import com.xbot.kotogram.core.resources.unknownerror
import com.xbot.kotogram.core.telegram.auth.AuthorizationCodeRequestError

internal fun AuthorizationCodeRequestError.localizedMessage(): StringResource = when (this) {
    AuthorizationCodeRequestError.InvalidPhoneNumber -> StringResource.Text(Res.string.phone_number_invalid)
    AuthorizationCodeRequestError.LimitExceeded -> StringResource.Text(Res.string.login_floodwait)
    AuthorizationCodeRequestError.PhoneLimitExceeded -> StringResource.Text(Res.string.login_floodwait)
    AuthorizationCodeRequestError.PhoneBanned -> StringResource.Text(Res.string.login_new_phonebannederror)
    AuthorizationCodeRequestError.AppOutdated -> StringResource.Text(Res.string.unknownerror)
    is AuthorizationCodeRequestError.Generic -> StringResource.Text(Res.string.unknownerror)
}
