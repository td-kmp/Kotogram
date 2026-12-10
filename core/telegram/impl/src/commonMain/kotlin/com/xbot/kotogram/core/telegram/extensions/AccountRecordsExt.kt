@file:Suppress("TooManyFunctions")

package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.account.AccountRecord
import com.xbot.kotogram.core.telegram.account.AccountRecordAttribute
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.account.AccountRecords
import com.xbot.kotogram.core.telegram.account.AuthAccountRecord
import kotlin.random.Random

internal val AccountRecords.running: List<AccountRecord>
    get() = records.filterNot(AccountRecord::isLoggedOut)

internal fun AccountRecords.unusedId(): AccountRecordId {
    val taken = records.mapTo(HashSet()) { it.id } + listOfNotNull(currentAuth?.id)
    return generateSequence { AccountRecordId(Random.nextLong(1, Long.MAX_VALUE)) }.first { it !in taken }
}

internal fun AccountRecords.withSignIn(id: AccountRecordId): AccountRecords = copy(currentAuth = AuthAccountRecord(id))

internal fun AccountRecords.withNewSignIn(): AccountRecords = if (currentAuth == null) withSignIn(unusedId()) else this

internal fun AccountRecords.withoutSignIn(): AccountRecords = copy(currentAuth = null)

internal fun AccountRecords.withCurrent(id: AccountRecordId): AccountRecords = copy(currentId = id)

// Adapted from TelegramCore's switchToAuthorizedAccount.
internal fun AccountRecords.signedIn(id: AccountRecordId): AccountRecords =
    withRecord(AccountRecord(id, [AccountRecordAttribute.SortOrder(nextSortOrder)]))
        .copy(currentId = id, currentAuth = null)

// Adapted from Telegram X: a user already signed in is switched to, and the new session logs out.
internal fun AccountRecords.alreadySignedIn(
    id: AccountRecordId,
    existing: AccountRecordId,
): AccountRecords = withRecord(AccountRecord(id, [AccountRecordAttribute.LoggedOut]))
    .copy(currentId = existing, currentAuth = null)

internal fun AccountRecords.adopted(id: AccountRecordId): AccountRecords =
    withRecord(AccountRecord(id, [AccountRecordAttribute.SortOrder(nextSortOrder)]))
        .copy(currentId = currentId ?: id)

// Adapted from TelegramCore's logoutFromAccount.
internal fun AccountRecords.loggedOut(id: AccountRecordId): AccountRecords {
    val record = records.firstOrNull { it.id == id }
    if (record == null || record.isLoggedOut) return this
    return withRecord(record.copy(attributes = record.attributes + AccountRecordAttribute.LoggedOut)).withoutCurrent(id)
}

internal fun AccountRecords.stillSignedIn(id: AccountRecordId): AccountRecords {
    val record = records.firstOrNull { it.id == id }
    if (record == null || !record.isLoggedOut) return this
    return withRecord(record.copy(attributes = record.attributes - AccountRecordAttribute.LoggedOut))
        .copy(currentId = currentId ?: id)
}

internal fun AccountRecords.removed(id: AccountRecordId): AccountRecords =
    copy(records = records.filterNot { it.id == id }).withoutCurrent(id)

// Adapted from TelegramCore's storeFutureLoginToken.
internal fun AccountRecords.withLoginToken(token: String): AccountRecords {
    if (token.isEmpty()) return this
    val others = storedLoginTokens.filterNot { it == token }
    return copy(storedLoginTokens = (listOf(token) + others).take(MAX_STORED_LOGIN_TOKENS))
}

private val AccountRecords.nextSortOrder: Int
    get() = (records.maxOfOrNull(AccountRecord::sortOrder) ?: 0) + 1

private fun AccountRecords.withRecord(record: AccountRecord): AccountRecords = copy(
    records = if (records.any { it.id == record.id }) {
        records.map { if (it.id == record.id) record else it }
    } else {
        records + record
    },
)

private fun AccountRecords.withoutCurrent(id: AccountRecordId): AccountRecords =
    if (currentId == id) copy(currentId = running.minByOrNull(AccountRecord::sortOrder)?.id) else this

// Copied from TDLib's limit on phoneNumberAuthenticationSettings.authentication_tokens.
private const val MAX_STORED_LOGIN_TOKENS = 20
