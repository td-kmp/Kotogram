package com.xbot.kotogram.core.telegram.account

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.io.IOException
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import kotlinx.io.write
import org.kotlincrypto.random.CryptoRand

// Adapted from Telegram for iOS's deviceSpecificEncryptionParameters: a random key in a file of the app's own directory.
internal class FileDeviceEncryptionKey(
    private val path: String,
) : DeviceEncryptionKey {
    private val mutex = Mutex()

    override suspend fun getOrCreate(): ByteArray = mutex.withLock {
        try {
            read() ?: create()
        } catch (e: IOException) {
            throw StorageCipherException("The device key can't be read or written", e)
        }
    }

    private fun read(): ByteArray? {
        val file = Path(path)
        if (!SystemFileSystem.exists(file)) return null
        return SystemFileSystem.source(file).buffered().use { it.readByteArray() }.takeIf { it.size == KEY_SIZE }
    }

    // Adapted from Telegram for iOS, which writes the key atomically: a torn write reads as no key yet.
    private fun create(): ByteArray {
        val key = CryptoRand.Default.nextBytes(ByteArray(KEY_SIZE))
        val file = Path(path)
        val temporary = Path("$path.tmp")
        file.parent?.let(SystemFileSystem::createDirectories)
        SystemFileSystem.sink(temporary).buffered().use { it.write(key) }
        SystemFileSystem.atomicMove(temporary, file)
        return key
    }

    private companion object {
        const val KEY_SIZE = 32
    }
}
