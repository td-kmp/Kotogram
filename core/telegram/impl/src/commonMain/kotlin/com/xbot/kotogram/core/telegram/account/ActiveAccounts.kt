package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.di.AccountGraph

data class ActiveAccounts(
    val primary: Account? = null,
    val accounts: List<Account> = [],
    val signIn: AccountGraph? = null,
)
