package com.xbot.kotogram.core.telegram.account

data class ActiveAccountsWithInfo(
    val primary: AccountRecordId? = null,
    val accounts: List<AccountWithInfo> = [],
)
