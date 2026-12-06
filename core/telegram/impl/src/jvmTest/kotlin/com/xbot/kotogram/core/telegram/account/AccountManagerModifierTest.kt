package com.xbot.kotogram.core.telegram.account

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AccountManagerModifierTest {
    @Test
    fun anAuthorizedSignInBecomesTheCurrentRecordWithTheNextSortOrder() {
        val first = AccountRecord(AccountRecordId(1), [AccountRecordAttribute.SortOrder(1)])
        val modifier = AccountManagerModifier(AccountRecords(records = [first], currentId = first.id))
        val auth = modifier.createAuth()

        modifier.switchToAuthorizedAccount(auth.id)

        assertEquals(AccountRecord(auth.id, [AccountRecordAttribute.SortOrder(2)]), modifier.records.last())
        assertEquals(auth.id, modifier.currentId)
        assertNull(modifier.currentAuth)
    }

    @Test
    fun loggingOutTheCurrentAccountMakesTheFirstRemainingOneCurrent() {
        val records = [1, 2, 3].map {
            AccountRecord(AccountRecordId(it.toLong()), [AccountRecordAttribute.SortOrder(it)])
        }
        val modifier = AccountManagerModifier(AccountRecords(records = records, currentId = AccountRecordId(1)))

        modifier.logoutFromAccount(AccountRecordId(1))

        assertTrue(modifier.records.first { it.id == AccountRecordId(1) }.isLoggedOut)
        assertEquals(AccountRecordId(2), modifier.currentId)
    }

    @Test
    fun aLogOutIsMarkedOnce() {
        val record = AccountRecord(AccountRecordId(1), [AccountRecordAttribute.SortOrder(1)])
        val modifier = AccountManagerModifier(AccountRecords(records = [record]))

        repeat(2) { modifier.logoutFromAccount(record.id) }

        assertEquals(1, modifier.records.single().attributes.count { it == AccountRecordAttribute.LoggedOut })
    }

    @Test
    fun storedLoginTokensKeepTheNewestTwentyWithoutRepeats() {
        val modifier = AccountManagerModifier(AccountRecords())

        (1..25).forEach { modifier.storeFutureLoginToken("token-$it") }
        modifier.storeFutureLoginToken("token-20")

        assertEquals(20, modifier.storedLoginTokens.size)
        assertEquals("token-20", modifier.storedLoginTokens.first())
        assertEquals(1, modifier.storedLoginTokens.count { it == "token-20" })
    }

    @Test
    fun aNewSignInNeverReusesAnIdInUse() {
        val taken = (1..50).map { AccountRecord(AccountRecordId(it.toLong())) }
        val modifier = AccountManagerModifier(AccountRecords(records = taken))

        val auth = modifier.createAuth()

        assertTrue(taken.none { it.id == auth.id })
        assertNotEquals(0, auth.id.value)
    }
}
