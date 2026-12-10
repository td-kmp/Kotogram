package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.account.AccountRecord
import com.xbot.kotogram.core.telegram.account.AccountRecordAttribute
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.account.AccountRecords
import com.xbot.kotogram.core.telegram.account.AuthAccountRecord
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class AccountRecordsExtTest {
    private val first = AccountRecord(AccountRecordId(1), [AccountRecordAttribute.SortOrder(1)])

    @Test
    fun aFinishedSignInBecomesTheCurrentRecordWithTheNextSortOrder() {
        val id = AccountRecordId(2)
        val records = AccountRecords(records = [first], currentId = first.id).withSignIn(id)

        val signedIn = records.signedIn(id)

        assertEquals(AccountRecord(id, [AccountRecordAttribute.SortOrder(2)]), signedIn.records.last())
        assertEquals(id, signedIn.currentId)
        assertNull(signedIn.currentAuth)
    }

    @Test
    fun aUserSignedInTwiceKeepsTheFirstAccountAndLogsTheSecondOut() {
        val id = AccountRecordId(2)
        val records = AccountRecords(records = [first], currentId = first.id).withSignIn(id)

        val result = records.alreadySignedIn(id, existing = first.id)

        assertEquals([first, AccountRecord(id, [AccountRecordAttribute.LoggedOut])], result.records)
        assertEquals(first.id, result.currentId)
        assertNull(result.currentAuth)
    }

    @Test
    fun loggingOutTheCurrentAccountMakesTheFirstRemainingOneCurrent() {
        val records = [1, 2, 3].map {
            AccountRecord(AccountRecordId(it.toLong()), [AccountRecordAttribute.SortOrder(it)])
        }

        val result = AccountRecords(records = records, currentId = AccountRecordId(1)).loggedOut(AccountRecordId(1))

        assertTrue(result.records.first { it.id == AccountRecordId(1) }.isLoggedOut)
        assertEquals(AccountRecordId(2), result.currentId)
    }

    @Test
    fun aLogOutIsMarkedOnce() {
        val records = AccountRecords(records = [first])

        val once = records.loggedOut(first.id)

        assertSame(once, once.loggedOut(first.id))
        assertEquals(1, once.records.single().attributes.count { it == AccountRecordAttribute.LoggedOut })
    }

    @Test
    fun aLogOutMarkTdlibContradictsGoesAndTheAccountIsCurrentWithoutAnother() {
        val marked = AccountRecords(records = [first]).loggedOut(first.id)

        val result = marked.stillSignedIn(first.id)

        assertEquals([first], result.records)
        assertEquals(first.id, result.currentId)
    }

    @Test
    fun aRemovedCurrentAccountHandsCurrentOn() {
        val second = AccountRecord(AccountRecordId(2), [AccountRecordAttribute.SortOrder(2)])

        val result = AccountRecords(records = [first, second], currentId = first.id).removed(first.id)

        assertEquals([second], result.records)
        assertEquals(second.id, result.currentId)
    }

    @Test
    fun anAdoptedAccountGoesLastAndIsCurrentOnlyWithoutOne() {
        val id = AccountRecordId(5)

        val withCurrent = AccountRecords(records = [first], currentId = first.id).adopted(id)
        val withoutCurrent = AccountRecords().adopted(id)

        assertEquals(AccountRecord(id, [AccountRecordAttribute.SortOrder(2)]), withCurrent.records.last())
        assertEquals(first.id, withCurrent.currentId)
        assertEquals(id, withoutCurrent.currentId)
    }

    @Test
    fun aNewSignInKeepsOneUnderWay() {
        val underWay = AccountRecords(currentAuth = AuthAccountRecord(AccountRecordId(7)))

        assertSame(underWay, underWay.withNewSignIn())
    }

    @Test
    fun storedLoginTokensKeepTheNewestTwentyWithoutRepeats() {
        val records = (1..25).fold(AccountRecords()) { current, index -> current.withLoginToken("token-$index") }
            .withLoginToken("token-20")
            .withLoginToken("")

        assertEquals(20, records.storedLoginTokens.size)
        assertEquals("token-20", records.storedLoginTokens.first())
        assertEquals(1, records.storedLoginTokens.count { it == "token-20" })
    }

    @Test
    fun aNewSignInNeverReusesAnIdInUse() {
        val taken = (1..50).map { AccountRecord(AccountRecordId(it.toLong())) }

        val id = AccountRecords(records = taken).unusedId()

        assertTrue(taken.none { it.id == id })
        assertNotEquals(0L, id.value)
    }
}
