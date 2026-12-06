package com.xbot.kotogram.feature.auth.impl

import arrow.core.Either
import arrow.core.right
import com.xbot.kotogram.core.telegram.account.AccountError
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.account.AccountRepository
import com.xbot.kotogram.core.telegram.account.AccountWithInfo
import com.xbot.kotogram.core.telegram.account.ActiveAccountsWithInfo
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeAccountRepository(
    private val auth: FakeUnauthorizedAuthRepository? = null,
) : AccountRepository {
    override val activeAccounts = MutableStateFlow(ActiveAccountsWithInfo())

    override val maximumAvailableAccounts = MutableStateFlow(MAXIMUM)

    var restarts = 0
        private set

    fun signInAnotherAccount() {
        activeAccounts.value =
            ActiveAccountsWithInfo(accounts = [AccountWithInfo(AccountRecordId(1), userId = 1, isPremium = false)])
    }

    override suspend fun beginNewAuth(): Either<AccountError, Unit> = Unit.right()

    override suspend fun cancelNewAuth() = Unit

    override suspend fun restartAuth() {
        restarts++
        auth?.authorizationState?.value = io.xbot.tdlib.api.AuthorizationStateWaitPhoneNumber
    }

    override suspend fun switchToAccount(id: AccountRecordId): Either<AccountError, Unit> = Unit.right()

    override suspend fun logoutFromAccount(id: AccountRecordId): Either<AccountError, Unit> = Unit.right()

    private companion object {
        const val MAXIMUM = 3
    }
}
