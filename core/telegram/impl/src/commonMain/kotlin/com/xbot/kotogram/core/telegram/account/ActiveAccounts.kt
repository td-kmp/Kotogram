package com.xbot.kotogram.core.telegram.account

data class ActiveAccounts(
    val primary: Account? = null,
    val accounts: List<Account> = [],
    val currentAuth: UnauthorizedAccount? = null,
)
