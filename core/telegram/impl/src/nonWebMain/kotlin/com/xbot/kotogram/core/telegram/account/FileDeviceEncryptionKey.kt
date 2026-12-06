package com.xbot.kotogram.core.telegram.account

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import kotlinx.io.write

// Adapted from Telegram for iOS's deviceSpecificEncryptionParameters: a random key in a file of the app's own directory.
internal class FileDeviceEncryptionKey(
    private val path: String,
) : DeviceEncryptionKey {
    private val mutex = Mutex()

    override suspend fun getOrCreate(): ByteArray = mutex.withLock { read() ?: create() }

    private fun read(): ByteArray? {
        val file = Path(path)
        if (!SystemFileSystem.exists(file)) return null
        return SystemFileSystem.source(file).buffered().use { it.readByteArray() }.takeIf { it.size == KEY_SIZE }
    }

    private fun create(): ByteArray {
        val key = secureRandomBytes(KEY_SIZE)
        val file = Path(path)
        file.parent?.let(SystemFileSystem::createDirectories)
        SystemFileSystem.sink(file).buffered().use { it.write(key) }
        return key
    }

    private companion object {
        const val KEY_SIZE = 32
    }
}
