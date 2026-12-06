package com.xbot.kotogram.core.telegram.account

import io.xbot.tdlib.api.TermsOfService

data class TermsOfServiceUpdate(
    val termsOfServiceId: String,
    val termsOfService: TermsOfService,
)
