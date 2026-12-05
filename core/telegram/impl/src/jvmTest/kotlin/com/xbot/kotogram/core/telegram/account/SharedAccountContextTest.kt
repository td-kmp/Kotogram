package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.AppCoroutineScope
import com.xbot.kotogram.core.telegram.di.TelegramDataDirectory
import com.xbot.kotogram.core.telegram.di.telegramImplModule
import io.xbot.tdlib.TdLib
import io.xbot.tdlib.api.AuthorizationStateWaitPhoneNumber
import io.xbot.tdlib.api.Destroy
import io.xbot.tdlib.api.LogOut
import io.xbot.tdlib.api.OptionValue
import io.xbot.tdlib.api.OptionValueBoolean
import io.xbot.tdlib.api.SetOption
import io.xbot.tdlib.api.SetTdlibParameters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.io.File
import java.nio.file.Files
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
        test: suspend Runtime.() -> Unit,
    ) = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(20.seconds) {
                val app = koinApplication {
                    modules(
                        telegramImplModule,
                        module {
                            single<TdLib> { tdLib }
                            single(TelegramDataDirectory) { root }
                            single { testArguments }
                            scope(AccountScope) {
                                scoped<TdlibOptions> { TestOptions(options) }
                            }
                        },
                    )
                }
                val runtime = Runtime(app.koin)
                runtime.accountManager.transaction(before)
                runtime.context.start()
                try {
                    runtime.test()
                } finally {
                    runtime.context.closeAll()
                    app.koin.get<CoroutineScope>(AppCoroutineScope).cancel()
                    app.close()
                }
            }
        }
    }

    private inner class Runtime(
        koin: Koin,
    ) {
        val context = koin.get<SharedAccountContext>()
        val accountManager = koin.get<AccountManager>()

        suspend fun awaitAuth(): UnauthorizedAccount {
            val auth = checkNotNull(context.active.first { it.currentAuth != null }.currentAuth)
            auth.authorizationState.first { it == AuthorizationStateWaitPhoneNumber }
            return auth
        }

        suspend fun signIn(
            userId: Long,
            isPremium: Boolean = false,
        ): Account {
            if (context.active.value.currentAuth == null) context.beginNewAuth()
            val auth = awaitAuth()
            tdLib.authorize(clientOf(auth.id), userId, isPremium)
            return context.active.first { active -> active.accounts.any { it.userId == userId } }
                .accounts.first { it.userId == userId }
        }

        fun clientOf(id: AccountRecordId): Int = checkNotNull(tdLib.clientOf("${directoryOf(id)}/db"))

        suspend fun awaitCondition(condition: () -> Boolean) {
            while (!condition()) delay(10)
        }
    }

    private fun directoryOf(id: AccountRecordId) = "$root/account-${id.value}"

    private class TestOptions(
        options: Map<String, OptionValue>,
    ) : TdlibOptions {
        override val options = flowOf(options)
    }
}

private val testArguments = InitializationArguments(
    apiId = 1,
    apiHash = "test",
    useTestDc = true,
    systemLanguageCode = "en",
    deviceModel = "kotogram test",
    systemVersion = "jvm",
    applicationVersion = "test",
)
