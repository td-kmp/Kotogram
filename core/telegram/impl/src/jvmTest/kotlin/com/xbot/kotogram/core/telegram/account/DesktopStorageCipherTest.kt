package com.xbot.kotogram.core.telegram.account

import kotlinx.coroutines.test.runTest
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopStorageCipherTest {
    private var stored: String? = null
    private var isLocked = false
    private val written = mutableListOf<String>()

    private val cipher = DesktopStorageCipher(
        isStoreAvailable = { true },
        read = {
            if (isLocked) throw IllegalStateException("The Keychain can't be read: -25308")
            stored
        },
        write = { value ->
            written += value
            stored = value
            true
        },
    )

    @Test
    fun aSecretStoreThatFailsForNowKeepsItsKey() = runTest {
        stored = Base64.getEncoder().encodeToString(ByteArray(KEY_SIZE) { 1 })
        isLocked = true

        val failure = assertFailsWith<StorageCipherException> { cipher.encrypt(byteArrayOf(1, 2, 3)) }

        assertFalse(failure.isDataLost)
        assertTrue(written.isEmpty())
    }

    @Test
    fun aKeyOfTheWrongSizeIsMadeAnew() = runTest {
        stored = Base64.getEncoder().encodeToString(ByteArray(KEY_SIZE / 2))

        val sealed = cipher.encrypt(byteArrayOf(1, 2, 3))

        assertEquals(1, written.size)
        assertEquals(KEY_SIZE, Base64.getDecoder().decode(written.single()).size)
        assertContentEquals(byteArrayOf(1, 2, 3), cipher.decrypt(sealed))
    }

    @Test
    fun dataAnotherKeySealedIsLost() = runTest {
        val sealed = cipher.encrypt(byteArrayOf(1, 2, 3))
        val other = DesktopStorageCipher(
            isStoreAvailable = { true },
            read = { Base64.getEncoder().encodeToString(ByteArray(KEY_SIZE) { 7 }) },
            write = { true },
        )

        val failure = assertFailsWith<StorageCipherException> { other.decrypt(sealed) }

        assertTrue(failure.isDataLost)
    }

    private companion object {
        const val KEY_SIZE = 32
    }
}
