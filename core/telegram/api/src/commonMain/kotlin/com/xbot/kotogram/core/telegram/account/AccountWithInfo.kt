package com.xbot.kotogram.core.telegram.account

data class AccountWithInfo(
    val id: AccountRecordId,
    val userId: Long,
    val isPremium: Boolean,
)
