package com.xbot.kotogram.core.telegram.account

import kotlin.random.Random

class AccountManagerModifier(
    initial: AccountRecords,
) {
    var state: AccountRecords = initial
        private set

    val records: List<AccountRecord> get() = state.records

    val currentId: AccountRecordId? get() = state.currentId

    val currentAuth: AuthAccountRecord? get() = state.currentAuth

    val storedLoginTokens: List<String> get() = state.storedLoginTokens

    fun updateRecord(
        id: AccountRecordId,
        update: (AccountRecord?) -> AccountRecord?,
    ) {
        val updated = update(state.records.firstOrNull { it.id == id })
        val records = when {
            updated == null -> state.records.filterNot { it.id == id }
            state.records.any { it.id == id } -> state.records.map { if (it.id == id) updated else it }
            else -> state.records + updated
        }
        state = state.copy(records = records)
    }

    fun setCurrentId(id: AccountRecordId?) {
        state = state.copy(currentId = id)
    }

    fun createAuth(): AuthAccountRecord {
        val auth = AuthAccountRecord(unusedId())
        state = state.copy(currentAuth = auth)
        return auth
    }

    fun removeAuth() {
        state = state.copy(currentAuth = null)
    }

    fun setStoredLoginTokens(tokens: List<String>) {
        state = state.copy(storedLoginTokens = tokens)
    }

    // Adapted from TelegramCore's switchToAuthorizedAccount.
    fun switchToAuthorizedAccount(id: AccountRecordId) {
        val sortOrder = (records.maxOfOrNull(AccountRecord::sortOrder) ?: 0) + 1
        updateRecord(id) { AccountRecord(id, [AccountRecordAttribute.SortOrder(sortOrder)]) }
        setCurrentId(id)
        removeAuth()
    }

    fun adoptAccount(id: AccountRecordId) {
        val sortOrder = (records.maxOfOrNull(AccountRecord::sortOrder) ?: 0) + 1
        updateRecord(id) { AccountRecord(id, [AccountRecordAttribute.SortOrder(sortOrder)]) }
        if (currentId == null) setCurrentId(id)
    }

    // Adapted from TelegramCore's logoutFromAccount.
    fun logoutFromAccount(id: AccountRecordId) {
        updateRecord(id) { record ->
            when {
                record == null || record.isLoggedOut -> record
                else -> record.copy(attributes = record.attributes + AccountRecordAttribute.LoggedOut)
            }
        }
        if (currentId == id) {
            setCurrentId(records.filterNot(AccountRecord::isLoggedOut).minByOrNull(AccountRecord::sortOrder)?.id)
        }
    }

    // Adapted from TelegramCore's storeFutureLoginToken.
    fun storeFutureLoginToken(token: String) {
        val others = storedLoginTokens.filterNot { it == token }
        setStoredLoginTokens((listOf(token) + others).take(MAX_STORED_LOGIN_TOKENS))
    }

    private fun unusedId(): AccountRecordId {
        val taken = state.records.mapTo(HashSet()) { it.id } + listOfNotNull(state.currentAuth?.id)
        return generateSequence { AccountRecordId(Random.nextLong(1, Long.MAX_VALUE)) }.first { it !in taken }
    }
}

// Copied from TDLib's limit on phoneNumberAuthenticationSettings.authentication_tokens.
private const val MAX_STORED_LOGIN_TOKENS = 20
