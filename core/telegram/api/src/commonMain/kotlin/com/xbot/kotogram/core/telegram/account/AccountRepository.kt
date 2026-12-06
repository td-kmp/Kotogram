package com.xbot.kotogram.core.telegram.account

import arrow.core.Either
import kotlinx.coroutines.flow.StateFlow

interface AccountRepository {
    val activeAccounts: StateFlow<ActiveAccountsWithInfo>

    val maximumAvailableAccounts: StateFlow<Int>

    suspend fun beginNewAuth(): Either<AccountError, Unit>

    suspend fun cancelNewAuth()

    suspend fun restartAuth()

    suspend fun switchToAccount(id: AccountRecordId): Either<AccountError, Unit>

    suspend fun logoutFromAccount(id: AccountRecordId): Either<AccountError, Unit>
}
