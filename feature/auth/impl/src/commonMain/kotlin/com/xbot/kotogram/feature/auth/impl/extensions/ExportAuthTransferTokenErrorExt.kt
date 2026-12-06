package com.xbot.kotogram.feature.auth.impl.extensions

import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.StringResource
import com.xbot.kotogram.core.resources.login_floodwait
import com.xbot.kotogram.core.resources.unknownerror
import com.xbot.kotogram.core.telegram.auth.ExportAuthTransferTokenError

internal fun ExportAuthTransferTokenError.localizedMessage(): StringResource = when (this) {
    ExportAuthTransferTokenError.LimitExceeded -> StringResource.Text(Res.string.login_floodwait)
    is ExportAuthTransferTokenError.Generic -> StringResource.Text(Res.string.unknownerror)
}
