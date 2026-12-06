package com.xbot.kotogram.feature.auth.impl.screen.qr

import com.xbot.kotogram.core.resources.StringResource

internal data class QrScreenState(
    val link: String? = null,
    val needsQrCode: Boolean = false,
    val error: StringResource? = null,
)
