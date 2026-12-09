package com.xbot.kotogram.core.telegram.account

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.Inject

@Inject
class AccountDatabase(
    private val id: AccountRecordId,
    private val client: AccountClient,
    private val arguments: InitializationArguments,
    private val directories: AccountDirectories,
    private val encryptionKey: DeviceEncryptionKey,
) {
    internal suspend fun open() {
        val error = setParameters() ?: return
        Logger.e { "TDLib can't open account ${id.value}, its files stay: $error" }
        client.close()
    }

    // Adapted from Postbox's SqliteValueBox: a wrong key starts the database over, any other failure leaves its files.
    private suspend fun setParameters(): TelegramError? {
        val key = try {
            encryptionKey.getOrCreate()
        } catch (e: StorageCipherException) {
            return TelegramError.Unavailable(e.message.orEmpty())
        }
        val parameters = arguments.parameters(
            databaseDirectory = directories.database(id),
            filesDirectory = directories.files(id),
            encryptionKey = key,
        )
        val error = client.request(parameters).leftOrNull()
        return if (error is TelegramError.Unauthorized) {
            Logger.e { "Account ${id.value} was kept under another key, its data goes" }
            directories.delete(id)
            client.request(parameters).leftOrNull()
        } else {
            error
        }
    }
}
