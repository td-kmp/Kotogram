package com.xbot.kotogram.core.telegram.account

import androidx.datastore.core.DataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.serializer
import okio.FileSystem
import java.io.IOException
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class EncryptedSerializerTest {
    private val location = "${Files.createTempDirectory("kotogram-encrypted")}/storage"
    private val cipher = FakeStorageCipher()

    @Test
    fun aKeyNotToBeHadNowFailsTheReadAndKeepsTheData() = runTest {
        opened { it.updateData { "kept" } }
        cipher.decryptFailure = StorageCipherException("The Keychain is locked")

        opened { storage ->
            assertFailsWith<IOException> { storage.data.first() }
            cipher.decryptFailure = null
            assertEquals("kept", storage.data.first())
        }
    }

    @Test
    fun dataItsKeyDoesntOpenStartsOver() = runTest {
        opened { it.updateData { "lost" } }
        cipher.decryptFailure = StorageCipherException("A storage doesn't open with its key", isDataLost = true)

        opened { storage -> assertEquals("", storage.data.first()) }
    }

    private suspend fun <T> opened(block: suspend (DataStore<String>) -> T): T {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val serializer = EncryptedSerializer(JsonSerializer(String.serializer(), ""), cipher)
        return try {
            block(OkioDataStoreFiles(FileSystem.SYSTEM).open(location, serializer, scope))
        } finally {
            scope.coroutineContext.job.cancelAndJoin()
        }
    }
}
