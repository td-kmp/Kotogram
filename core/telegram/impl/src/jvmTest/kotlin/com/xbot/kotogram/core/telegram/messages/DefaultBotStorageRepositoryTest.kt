package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DefaultBotStorageRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-bot-storage").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aBotsDeviceStorageKeepsItsValuesWithinItsQuota() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val storage = account.koinScope.get<BotStorageRepository>()

        storage.setBotStorageValue(BOT, "theme", "dark")
        storage.setBotStorageValue(OTHER_BOT, "theme", "light")
        val tooLarge = storage.setBotStorageValue(BOT, "save", "x".repeat(6 * 1024 * 1024))

        assertEquals(BotStorageError.QuotaExceeded, tooLarge.leftOrNull())
        assertEquals("dark", storage.getBotStorageValue(BOT, "theme").getOrNull())
        assertEquals(null, storage.getBotStorageValue(BOT, "save").getOrNull())
        storage.clearBotStorage(BOT)
        assertEquals(null, storage.getBotStorageValue(BOT, "theme").getOrNull())
        assertEquals("light", storage.getBotStorageValue(OTHER_BOT, "theme").getOrNull())
    }

    @Test
    fun aSecureStorageHoldsTenKeysABot() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val storage = account.koinScope.get<BotStorageRepository>()

        repeat(10) { storage.setSecureStorageValue(BOT, "key$it", "value$it") }
        val eleventh = storage.setSecureStorageValue(BOT, "key10", "value10")

        assertEquals(BotStorageError.QuotaExceeded, eleventh.leftOrNull())
        assertEquals(
            SecureStorageValue("value3", canRestore = false),
            storage.getSecureStorageValue(BOT, "key3").getOrNull(),
        )
        storage.setSecureStorageValue(BOT, "key3", null)
        assertEquals(null, storage.getSecureStorageValue(BOT, "key3").getOrNull()?.value)
    }

    @Test
    fun theValuesOfAnAccountNoLongerHereCanBeRestored() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val storage = account.koinScope.get<BotStorageRepository>()
        account.koinScope.get<AppSecureStorage>().data.updateData {
            SecureStorages(
                mapOf(
                    "old" to
                        SecureStorage(
                            userId = 7,
                            userName = "Old",
                            createdAt = 1,
                            editedAt = 2,
                            bots = mapOf(BOT to mapOf("pin" to "1234")),
                        ),
                ),
            )
        }

        assertEquals(SecureStorageValue(null, canRestore = true), storage.getSecureStorageValue(BOT, "pin").getOrNull())
        val restorable = storage.checkSecureStorageRestoreAvailability(BOT, "pin").getOrNull()
        assertEquals(listOf(RestorableSecureStorage("old", "Old", 2)), restorable)
        storage.transferSecureStorageValues("old", BOT)

        assertEquals(
            SecureStorageValue("1234", canRestore = false),
            storage.getSecureStorageValue(BOT, "pin").getOrNull(),
        )
        assertTrue("old" !in account.koinScope.get<AppSecureStorage>().data.data.first().storages)
        val notEmpty = storage.checkSecureStorageRestoreAvailability(BOT, "pin")
        assertEquals(BotStorageError.StorageNotEmpty, notEmpty.leftOrNull())
    }

    @Test
    fun aBotsBiometryGetsADeviceIdOnce() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val storage = account.koinScope.get<BotStorageRepository>()

        storage.updateBotBiometricsState(BOT) { it.copy(accessRequested = true) }
        val first = storage.botBiometricsState(BOT).first { it != null }
        storage.updateBotBiometricsState(BOT) { it.copy(accessGranted = true, token = "sealed") }

        val second = storage.botBiometricsState(BOT).first { it?.accessGranted == true }
        assertEquals(first?.deviceId, second?.deviceId)
        assertEquals("sealed", second?.token)
        assertEquals(setOf(BOT), storage.botsWithBiometricState().first())
    }

    private companion object {
        const val BOT = 100L
        const val OTHER_BOT = 200L
    }
}
