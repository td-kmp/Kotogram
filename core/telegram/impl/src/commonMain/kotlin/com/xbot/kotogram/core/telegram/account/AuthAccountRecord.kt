package com.xbot.kotogram.core.telegram.account

import kotlinx.serialization.Serializable

@Serializable
data class AuthAccountRecord(
    val id: AccountRecordId,
)
