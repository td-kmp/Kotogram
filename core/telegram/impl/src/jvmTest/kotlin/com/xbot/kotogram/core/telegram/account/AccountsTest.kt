package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.extensions.unusedId
import com.xbot.kotogram.core.telegram.extensions.withSignIn
import io.xbot.tdlib.api.Close
import io.xbot.tdlib.api.Destroy
import io.xbot.tdlib.api.Error
import io.xbot.tdlib.api.LogOut
import io.xbot.tdlib.api.OptionValue
import io.xbot.tdlib.api.OptionValueBoolean
import io.xbot.tdlib.api.SetOption
import io.xbot.tdlib.api.SetTdlibParameters
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.nio.file.Files
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class AccountsTest {
    private val root = Files.createTempDirectory("kotogram-accounts").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theFirstStartBeginsASignIn() = runtime {
        awaitAuth()

        assertNull(accounts.active.value.primary)
    }

    @Test
    fun aFinishedSignInBecomesThePrimaryAccount() = runtime {
        val account = signIn(userId = 42)

        val active = accounts.active.value
        assertEquals(account.id, active.primary?.id)
        assertNull(active.signIn)
        val records = registry.data.first()
        assertEquals(AccountRecord(account.id, [AccountRecordAttribute.SortOrder(1)]), records.records.single())
        assertEquals(account.id, records.currentId)
    }

    @Test
    fun aFinishedSignInKeepsItsGraph() = runtime {
        val auth = awaitAuth()

        tdLib.authorize(clientOf(auth.id), userId = 42)

        assertSame(auth, accounts.active.first { it.primary != null }.primary?.graph)
    }

    @Test
    fun switchingMakesAnotherAccountPrimary() = runtime {
        val first = signIn(userId = 1)
        signIn(userId = 2)

        assertTrue(accounts.switchToAccount(first.id).isRight())

        accounts.active.first { it.primary?.id == first.id }
        assertEquals(first.id, registry.data.first().currentId)
    }

    @Test
    fun anAccountClosedWithoutALogOutKeepsItsRecordAndFiles() = runtime {
        val first = signIn(userId = 1)
        val second = signIn(userId = 2)

        val kept = databaseFileOf(second.id)

        second.graph.client.close()

        assertEquals([first.id], accounts.active.first { it.accounts.size == 1 }.accounts.map { it.id })
        assertEquals([first.id, second.id], registry.data.first().records.map { it.id })
        assertTrue(kept.exists())
    }

    @Test
    fun aRestartedSignInDestroysTheOldOne() = runtime {
        val old = awaitAuth()
        val oldClient = clientOf(old.id)
        databaseFileOf(old.id)

        accounts.restartAuth()

        val restarted = accounts.active.first { it.signIn != null && it.signIn != old }.signIn
        assertNotEquals(old.id, restarted?.id)
        awaitCondition { tdLib.requestsOf(oldClient).any { it is Destroy } }
        awaitCondition { !File(directoryOf(old.id)).exists() }
    }

    @Test
    fun aLogOutSwitchesAtOnceAndFinishesInTheBackground() = runtime {
        val first = signIn(userId = 1)
        val second = signIn(userId = 2)
        val secondClient = clientOf(second.id)
        databaseFileOf(second.id)

        accounts.logoutFromAccount(second.id)

        assertEquals([first.id], accounts.active.first { it.primary?.id == first.id }.accounts.map { it.id })
        val records = registry.data.first { records -> records.records.none { it.id == second.id } }
        assertTrue(tdLib.requestsOf(secondClient).any { it is LogOut })
        assertTrue("token-$secondClient" in records.storedLoginTokens)
        awaitCondition { !File(directoryOf(second.id)).exists() }
    }

    @Test
    fun loggingOutTheLastAccountBeginsASignIn() = runtime {
        val account = signIn(userId = 1)

        accounts.logoutFromAccount(account.id)

        accounts.active.first { it.primary == null && it.signIn != null }
    }

    @Test
    fun anAccountEndedElsewhereGoes() = runtime {
        val first = signIn(userId = 1)
        val second = signIn(userId = 2)

        tdLib.endRemotely(clientOf(second.id))

        assertEquals([first.id], accounts.active.first { it.accounts.size == 1 }.accounts.map { it.id })
        registry.data.first { records -> records.records.none { it.id == second.id } }
    }

    @Test
    fun aUserAlreadySignedInIsSwitchedToAndTheNewSessionLogsOut() = runtime {
        val existing = signIn(userId = 42)
        accounts.beginNewAuth()
        val auth = awaitAuth()
        val duplicateClient = clientOf(auth.id)

        tdLib.authorize(duplicateClient, userId = 42)

        assertEquals(existing.id, accounts.active.first { it.signIn == null }.primary?.id)
        registry.data.first { records -> records.records.map { it.id } == [existing.id] }
        assertTrue(tdLib.requestsOf(duplicateClient).any { it is LogOut })
    }

    @Test
    fun threeAccountsAreTheLimitAndPremiumRaisesItToFour() = runtime {
        repeat(3) { signIn(userId = it + 1L) }
        assertTrue(accounts.beginNewAuth().isLeft())

        tdLib.authorize(clientOf(accounts.active.value.accounts.first().id), userId = 1, isPremium = true)
        accounts.maximumAvailableAccounts.first { it == 4 }
        assertTrue(accounts.beginNewAuth().isRight())
    }

    @Test
    fun aCancelledSignInIsDestroyed() = runtime {
        signIn(userId = 1)
        accounts.beginNewAuth()
        val auth = awaitAuth()
        val authClient = clientOf(auth.id)
        databaseFileOf(auth.id)

        accounts.cancelNewAuth()

        accounts.active.first { it.signIn == null }
        awaitCondition { tdLib.requestsOf(authClient).any { it is Destroy } }
        awaitCondition { !File(directoryOf(auth.id)).exists() }
    }

    @Test
    fun directoriesNoRecordNamesAreRemovedAtStart() {
        val orphan = File("$root/account-999/db").apply { mkdirs() }

        runtime {
            awaitAuth()
            assertFalse(orphan.parentFile.exists())
        }
    }

    @Test
    fun aLostRegistryAdoptsTheAccountsSignedInOnDisk() {
        for (account in [3L to 30L, 5L to 50L]) {
            val database = "${directoryOf(AccountRecordId(account.first))}/db"
            File(database).mkdirs()
            tdLib.sessions[database] = FakeTdLib.Session(userId = account.second, isPremium = false)
        }
        val interrupted = File("${directoryOf(AccountRecordId(9))}/db").apply { mkdirs() }

        runtime {
            val active = accounts.active.first { it.accounts.size == 2 }

            assertEquals(setOf(30L, 50L), active.accounts.map { it.userId }.toSet())
            assertEquals(setOf(3L, 5L), registry.data.first().records.map { it.id.value }.toSet())
            assertNull(active.signIn)
            assertFalse(interrupted.parentFile.exists())
        }
    }

    @Test
    fun anUnknownDirectoryUnderAnotherKeyGoes() {
        val database = "${directoryOf(AccountRecordId(7))}/db"
        val lost = File(database, "td.binlog").apply {
            parentFile.mkdirs()
            writeText("lost")
        }
        tdLib.openFailures[database] =
            ConcurrentLinkedQueue([Error(code = 401, message = "Wrong database encryption key")])

        runtime {
            awaitAuth()

            assertFalse(lost.parentFile.parentFile.exists())
        }
    }

    @Test
    fun anUnknownDirectoryTdlibCantOpenStays() {
        val database = "${directoryOf(AccountRecordId(7))}/db"
        val kept = File(database, "td.binlog").apply {
            parentFile.mkdirs()
            writeText("kept")
        }
        tdLib.sessions[database] = FakeTdLib.Session(userId = 7, isPremium = false)
        tdLib.openFailures[database] = ConcurrentLinkedQueue([Error(code = 400, message = "Can't lock file")])

        runtime {
            awaitAuth()

            assertTrue(kept.exists())
            assertTrue(registry.data.first().records.isEmpty())
        }
    }

    @Test
    fun aLogOutCutShortResumesAtStart() {
        val id = AccountRecordId(7)
        val record = AccountRecord(id, [AccountRecordAttribute.SortOrder(1), AccountRecordAttribute.LoggedOut])
        tdLib.unfinishedLogOuts += "${directoryOf(id)}/db"

        runtime(before = { copy(records = [record]) }) {
            registry.data.first { it.records.isEmpty() }
            awaitAuth()
        }
    }

    @Test
    fun aLogOutMarkTdlibContradictsGoesAndTheAccountStays() {
        val id = AccountRecordId(7)
        val record = AccountRecord(id, [AccountRecordAttribute.SortOrder(1), AccountRecordAttribute.LoggedOut])
        tdLib.sessions["${directoryOf(id)}/db"] = FakeTdLib.Session(userId = 42, isPremium = false)

        runtime(before = { copy(records = [record]) }) {
            val active = accounts.active.first { it.primary != null }

            assertEquals(id, active.primary?.id)
            assertNull(active.signIn)
            assertEquals([AccountRecord(id, [AccountRecordAttribute.SortOrder(1)])], registry.data.first().records)
            assertTrue(tdLib.requestsOf(clientOf(id)).none { it is LogOut })
        }
    }

    @Test
    fun anAccountIsMarkedLoggedOutOnlyOnceTdlibLogsItOut() = runtime {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.stalledLogOuts += client

        coroutineScope {
            val logOut = launch { accounts.logoutFromAccount(account.id) }
            awaitCondition { tdLib.requestsOf(client).any { it is LogOut } }

            assertFalse(registry.data.first().records.single().isLoggedOut)
            assertEquals(account.id, accounts.active.value.primary?.id)
            logOut.cancel()
        }
    }

    @Test
    fun aLogOutUnderWayIsLeftToFinishBeforeItsFilesGo() = runtime {
        val auth = awaitAuth()
        val client = clientOf(auth.id)
        databaseFileOf(auth.id)
        tdLib.pendingLogOuts += client

        tdLib.endRemotely(client)
        accounts.active.first { it.signIn != null && it.signIn != auth }
        assertTrue(File(directoryOf(auth.id)).exists())

        tdLib.finishLogOut(client)
        awaitCondition { !File(directoryOf(auth.id)).exists() }
        assertTrue(tdLib.requestsOf(client).none { it is Destroy })
    }

    @Test
    fun aSignInInProgressResumesAfterARestart() {
        var resumed: AccountRecordId? = null

        runtime(before = { withSignIn(unusedId()).also { resumed = it.currentAuth?.id } }) {
            assertEquals(resumed, awaitAuth().id)
        }
    }

    @Test
    fun anAccountOutlivesClosingTheApp() {
        var account: AccountRecordId? = null
        runtime {
            account = signIn(userId = 42).id
            accounts.closeAll()
            val loggedOut = withTimeoutOrNull(1.seconds) {
                registry.data.first { records -> records.records.any(AccountRecord::isLoggedOut) }
            }
            assertNull(loggedOut)
        }

        runtime {
            assertEquals(account, accounts.active.first { it.primary != null }.primary?.id)
            assertTrue(tdLib.requestsOf(clientOf(checkNotNull(account))).none { it is LogOut })
        }
    }

    @Test
    fun aSignInOutlivesClosingTheApp() {
        var auth: AccountRecordId? = null
        runtime { auth = awaitAuth().id }

        runtime {
            assertEquals(auth, awaitAuth().id)
        }
    }

    @Test
    fun atAColdStartTheCurrentAccountComesFirstAndTheOthersTogether() {
        var first: AccountRecordId? = null
        var current: AccountRecordId? = null
        runtime {
            first = signIn(userId = 1).id
            current = signIn(userId = 2).id
        }
        val firstDatabase = "${directoryOf(checkNotNull(first))}/db"
        val currentDatabase = "${directoryOf(checkNotNull(current))}/db"
        tdLib.heldDirectories.addAll(listOf(firstDatabase, currentDatabase))

        runtime {
            awaitCondition { tdLib.clientOf(firstDatabase) != null && tdLib.clientOf(currentDatabase) != null }
            tdLib.release(firstDatabase)
            assertNull(withTimeoutOrNull(1.seconds) { accounts.active.first { it.primary != null } })

            tdLib.release(currentDatabase)

            val active = accounts.active.first { it.primary != null }
            assertEquals(current, active.primary?.id)
            assertEquals([first, current], active.accounts.map { it.id })
        }
    }

    @Test
    fun anAccountThatCantBeOpenedKeepsItsFiles() {
        val id = AccountRecordId(7)
        val database = "${directoryOf(id)}/db"
        val kept = File(database, "td.binlog").apply {
            parentFile.mkdirs()
            writeText("kept")
        }
        tdLib.sessions[database] = FakeTdLib.Session(userId = 7, isPremium = false)
        tdLib.openFailures[database] = ConcurrentLinkedQueue([Error(code = 400, message = "Can't lock file")])

        runtime(before = { copy(records = [AccountRecord(id, [AccountRecordAttribute.SortOrder(1)])]) }) {
            awaitCondition { tdLib.clientOf(database)?.let(tdLib::requestsOf).orEmpty().any { it is Close } }

            assertTrue(kept.exists())
            assertEquals([id], registry.data.first().records.map { it.id })
            assertNull(accounts.active.value.primary)
        }
    }

    @Test
    fun anAccountKeptUnderAnotherKeyStartsOver() {
        val id = AccountRecordId(7)
        val database = "${directoryOf(id)}/db"
        val lost = File(database, "td.binlog").apply {
            parentFile.mkdirs()
            writeText("lost")
        }
        tdLib.openFailures[database] =
            ConcurrentLinkedQueue([Error(code = 401, message = "Wrong database encryption key")])

        runtime(before = { copy(records = [AccountRecord(id, [AccountRecordAttribute.SortOrder(1)])]) }) {
            registry.data.first { it.records.isEmpty() }

            awaitAuth()
            assertFalse(lost.exists())
        }
    }

    @Test
    fun anAccountWhoseDeviceKeyCantBeReadKeepsItsFiles() {
        val id = AccountRecordId(7)
        val kept = File("${directoryOf(id)}/db", "td.binlog").apply {
            parentFile.mkdirs()
            writeText("kept")
        }
        File(root, "device.key").mkdirs()

        runtime(before = { copy(records = [AccountRecord(id, [AccountRecordAttribute.SortOrder(1)])]) }) {
            awaitCondition { tdLib.allRequests().any { it is Close } }

            assertTrue(tdLib.allRequests().none { it is SetTdlibParameters })
            assertTrue(kept.exists())
            assertEquals([id], registry.data.first().records.map { it.id })
        }
    }

    @Test
    fun anInstanceGetsItsOptionsBeforeItsParameters() = runtime(
        options = mapOf("test_option" to OptionValueBoolean(true)),
    ) {
        val client = clientOf(awaitAuth().id)

        val requests = tdLib.requestsOf(client)
        val option = requests.indexOfFirst { it is SetOption && it.name == "test_option" }
        val parameters = requests.indexOfFirst { it is SetTdlibParameters }
        assertTrue(option in 0..<parameters)
    }

    private fun runtime(
        options: Map<String, OptionValue> = emptyMap(),
        before: AccountRecords.() -> AccountRecords = { this },
        test: suspend TelegramTestRuntime.() -> Unit,
    ) = runTelegram(tdLib, root, options, before = before, test = test)

    private fun directoryOf(id: AccountRecordId) = "$root/account-${id.value}"

    private fun databaseFileOf(id: AccountRecordId) = File("${directoryOf(id)}/db", "td.binlog").apply {
        parentFile.mkdirs()
        writeText("data")
    }
}
