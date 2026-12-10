package com.xbot.kotogram.core.telegram.account

import kotlinx.serialization.Serializable

@Serializable
data class AccountRecords(
    val records: List<AccountRecord> = [],
    val currentId: AccountRecordId? = null,
    val currentAuth: AuthAccountRecord? = null,
    val storedLoginTokens: List<String> = [],
)
