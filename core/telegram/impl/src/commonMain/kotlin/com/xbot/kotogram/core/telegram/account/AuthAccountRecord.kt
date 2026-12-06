package com.xbot.kotogram.core.telegram.account

import kotlinx.serialization.Serializable

@Serializable
internal data class AuthAccountRecord(
    val id: AccountRecordId,
)
