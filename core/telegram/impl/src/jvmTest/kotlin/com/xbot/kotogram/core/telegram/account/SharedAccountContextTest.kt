package com.xbot.kotogram.core.telegram.account

import io.xbot.tdlib.api.Close
import io.xbot.tdlib.api.Destroy
import io.xbot.tdlib.api.Error
import io.xbot.tdlib.api.LogOut
import io.xbot.tdlib.api.OptionValue
import io.xbot.tdlib.api.OptionValueBoolean
import io.xbot.tdlib.api.SetOption
import io.xbot.tdlib.api.SetTdlibParameters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.nio.file.Files
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class SharedAccountContextTest {
    private val root = Files.createTempDirectory("kotogram-accounts").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theFirstStartBeginsASignIn() = runtime {
        awaitAuth()

        assertNull(context.active.value.primary)
    }

    @Test
    fun aFinishedSignInBecomesThePrimaryAccount() = runtime {
        val account = signIn(userId = 42)

        val active = context.active.value
        assertEquals(account.id, active.primary?.id)
        assertNull(active.currentAuth)
        val records = accountManager.records.first()
        assertEquals(AccountRecord(account.id, [AccountRecordAttribute.SortOrder(1)]), records.records.single())
        assertEquals(account.id, records.currentId)
    }

    @Test
    fun aLogOutSwitchesAtOnceAndFinishesInTheBackground() = runtime {
        val first = signIn(userId = 1)
        val second = signIn(userId = 2)
        val secondClient = clientOf(second.id)

        context.logoutFromAccount(second.id)

        assertEquals([first.id], context.active.first { it.primary?.id == first.id }.accounts.map { it.id })
        val records = accountManager.records.first { records -> records.records.none { it.id == second.id } }
        assertTrue(tdLib.requestsOf(secondClient).any { it is LogOut })
        assertTrue("token-$secondClient" in records.storedLoginTokens)
        assertFalse(File(directoryOf(second.id)).exists())
    }

    @Test
    fun loggingOutTheLastAccountBeginsASignIn() = runtime {
        val account = signIn(userId = 1)

        context.logoutFromAccount(account.id)

        context.active.first { it.primary == null && it.currentAuth != null }
    }

    @Test
    fun anAccountEndedElsewhereGoes() = runtime {
        val first = signIn(userId = 1)
        val second = signIn(userId = 2)

        tdLib.endRemotely(clientOf(second.id))

        assertEquals([first.id], context.active.first { it.accounts.size == 1 }.accounts.map { it.id })
        accountManager.records.first { records -> records.records.none { it.id == second.id } }
    }

    @Test
    fun aUserAlreadySignedInIsSwitchedToAndTheNewSessionLogsOut() = runtime {
        val existing = signIn(userId = 42)
        context.beginNewAuth()
        val auth = awaitAuth()
        val duplicateClient = clientOf(auth.id)

        tdLib.authorize(duplicateClient, userId = 42)

        assertEquals(existing.id, context.active.first { it.currentAuth == null }.primary?.id)
        accountManager.records.first { records -> records.records.map { it.id } == [existing.id] }
        assertTrue(tdLib.requestsOf(duplicateClient).any { it is LogOut })
    }

    @Test
    fun threeAccountsAreTheLimitAndPremiumRaisesItToFour() = runtime {
        repeat(3) { signIn(userId = it + 1L) }
        assertTrue(context.beginNewAuth().isLeft())

        tdLib.authorize(clientOf(context.active.value.accounts.first().id), userId = 1, isPremium = true)
        context.maximumAvailableAccounts.first { it == 4 }
        assertTrue(context.beginNewAuth().isRight())
    }

    @Test
    fun aCancelledSignInIsDestroyed() = runtime {
        signIn(userId = 1)
        context.beginNewAuth()
        val auth = awaitAuth()
        val authClient = clientOf(auth.id)

        context.cancelNewAuth()

        context.active.first { it.currentAuth == null }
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
            val active = context.active.first { it.accounts.size == 2 }

            assertEquals(setOf(30L, 50L), active.accounts.map { it.userId }.toSet())
            assertEquals(setOf(3L, 5L), accountManager.records.first().records.map { it.id.value }.toSet())
            assertNull(active.currentAuth)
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
            assertTrue(accountManager.records.first().records.isEmpty())
        }
    }

    @Test
    fun aLogOutCutShortResumesAtStart() {
        val id = AccountRecordId(7)
        tdLib.unfinishedLogOuts += "${directoryOf(id)}/db"

        runtime(
            before = {
                updateRecord(id) {
                    AccountRecord(id, [AccountRecordAttribute.SortOrder(1), AccountRecordAttribute.LoggedOut])
                }
            },
        ) {
            accountManager.records.first { it.records.isEmpty() }
            awaitAuth()
        }
    }

    @Test
    fun aSignInInProgressResumesAfterARestart() {
        var resumed: AccountRecordId? = null

        runtime(before = { resumed = createAuth().id }) {
            assertEquals(resumed, awaitAuth().id)
        }
    }

    @Test
    fun anAccountOutlivesClosingTheApp() {
        var account: AccountRecordId? = null
        runtime {
            account = signIn(userId = 42).id
            context.closeAll()
            val loggedOut = withTimeoutOrNull(1.seconds) {
                accountManager.records.first { records -> records.records.any(AccountRecord::isLoggedOut) }
            }
            assertNull(loggedOut)
        }

        runtime {
            assertEquals(account, context.active.first { it.primary != null }.primary?.id)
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
            assertNull(withTimeoutOrNull(1.seconds) { context.active.first { it.primary != null } })

            tdLib.release(currentDatabase)

            val active = context.active.first { it.primary != null }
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

        runtime(before = { updateRecord(id) { AccountRecord(id, [AccountRecordAttribute.SortOrder(1)]) } }) {
            awaitCondition { tdLib.clientOf(database)?.let(tdLib::requestsOf).orEmpty().any { it is Close } }

            assertTrue(kept.exists())
            assertEquals([id], accountManager.records.first().records.map { it.id })
            assertNull(context.active.value.primary)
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

        runtime(before = { updateRecord(id) { AccountRecord(id, [AccountRecordAttribute.SortOrder(1)]) } }) {
            accountManager.records.first { it.records.isEmpty() }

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

        runtime(before = { updateRecord(id) { AccountRecord(id, [AccountRecordAttribute.SortOrder(1)]) } }) {
            awaitCondition { tdLib.allRequests().any { it is Close } }

            assertTrue(tdLib.allRequests().none { it is SetTdlibParameters })
            assertTrue(kept.exists())
            assertEquals([id], accountManager.records.first().records.map { it.id })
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
        before: AccountManagerModifier.() -> Unit = {},
        test: suspend TelegramTestRuntime.() -> Unit,
    ) = runTelegram(tdLib, root, options, before = before, test = test)

    private fun directoryOf(id: AccountRecordId) = "$root/account-${id.value}"
}
