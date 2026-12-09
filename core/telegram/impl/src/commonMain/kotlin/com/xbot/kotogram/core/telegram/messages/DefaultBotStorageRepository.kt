package com.xbot.kotogram.core.telegram.messages

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.account.AccountRepository
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import okio.IOException
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

// Adapted from TelegramCore's bot storage and biometry in BotWebView.swift and WebUI's WebAppSecureStorage.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultBotStorageRepository(
    private val store: AccountClient.Store,
    private val storages: AccountBotStorages,
    private val secure: AppSecureStorage,
    private val accounts: AccountRepository,
) : BotStorageRepository {
    override suspend fun getBotStorageValue(
        botUserId: Long,
        key: String,
    ): Either<BotStorageError, String?> = storing {
        storages.device(botUserId).data.first()[stringPreferencesKey(key)].right()
    }

    override suspend fun setBotStorageValue(
        botUserId: Long,
        key: String,
        value: String?,
    ): Either<BotStorageError, Unit> = storing {
        var isExceeded = false
        storages.device(botUserId).updateData { current ->
            val changed = current.toMutablePreferences()
            if (value == null) changed.remove(stringPreferencesKey(key)) else changed[stringPreferencesKey(key)] = value
            val size = changed.asMap().values.sumOf { (it as String).encodeToByteArray().size }
            if (size > MAX_BOT_STORAGE_SIZE) current.also { isExceeded = true } else changed
        }
        if (isExceeded) BotStorageError.QuotaExceeded.left() else Unit.right()
    }

    override suspend fun clearBotStorage(botUserId: Long): Either<BotStorageError, Unit> = storing {
        storages.device(botUserId).updateData { emptyPreferences() }
        Unit.right()
    }

    override suspend fun getSecureStorageValue(
        botUserId: Long,
        key: String,
    ): Either<BotStorageError, SecureStorageValue> = secureStoring {
        val all = secure.data.data.first()
        val values = all.ownStorage()?.bots?.get(botUserId).orEmpty()
        val value = values[key]
        SecureStorageValue(
            value,
            canRestore =
                value == null && values.isEmpty() && all.restorable(botUserId, key).isNotEmpty(),
        )
            .right()
    }

    override suspend fun setSecureStorageValue(
        botUserId: Long,
        key: String,
        value: String?,
    ): Either<BotStorageError, Unit> = secureStoring {
        val owner = owner() ?: return@secureStoring BotStorageError.Unknown.left()
        var isExceeded = false
        secure.data.updateData { all ->
            val id = all.ownId() ?: newStorageId()
            val storage = all.storages[id] ?: owner.newStorage()
            val values = storage.bots[botUserId].orEmpty()
            val changed = if (value == null) values - key else values + (key to value)
            when {
                value == null && id !in all.storages -> all
                changed.size > MAX_SECURE_STORAGE_KEYS -> all.also { isExceeded = true }
                else -> all.copy(storages = all.storages + (id to owner.edited(storage, botUserId, changed)))
            }
        }
        if (isExceeded) BotStorageError.QuotaExceeded.left() else Unit.right()
    }

    override suspend fun clearSecureStorage(botUserId: Long): Either<BotStorageError, Unit> = secureStoring {
        val owner = owner() ?: return@secureStoring BotStorageError.Unknown.left()
        secure.data.updateData { all ->
            val id = all.ownId()
            val storage = id?.let(all.storages::get)
            if (id == null || storage == null) {
                all
            } else {
                all.copy(
                    storages =
                        all.storages + (id to storage.copy(bots = storage.bots - botUserId, editedAt = owner.now)),
                )
            }
        }
        Unit.right()
    }

    override suspend fun checkSecureStorageRestoreAvailability(
        botUserId: Long,
        key: String,
    ): Either<BotStorageError, List<RestorableSecureStorage>> = secureStoring {
        val all = secure.data.data.first()
        if (all.ownStorage()?.bots?.get(botUserId).orEmpty().isNotEmpty()) {
            BotStorageError.StorageNotEmpty.left()
        } else {
            all.restorable(botUserId, key).right()
        }
    }

    override suspend fun transferSecureStorageValues(
        fromStorageId: String,
        botUserId: Long,
    ): Either<BotStorageError, Unit> = secureStoring {
        val owner = owner() ?: return@secureStoring BotStorageError.Unknown.left()
        var error: BotStorageError? = null
        secure.data.updateData { all ->
            val from = all.storages[fromStorageId]
            val values = from?.bots?.get(botUserId)
            val id = all.ownId() ?: newStorageId()
            val storage = all.storages[id] ?: owner.newStorage()
            when {
                from == null || values == null -> all.also { error = BotStorageError.StorageNotFound }

                storage.bots[botUserId].orEmpty().isNotEmpty() -> all.also { error = BotStorageError.StorageNotEmpty }

                else -> {
                    val left = from.copy(bots = from.bots - botUserId)
                    val moved = all.storages + (id to owner.edited(storage, botUserId, values))
                    all.copy(
                        storages = if (left.bots.isEmpty()) moved - fromStorageId else moved +
                            (fromStorageId to left),
                    )
                }
            }
        }
        error?.left() ?: Unit.right()
    }

    override fun botBiometricsState(botUserId: Long): Flow<BotBiometricsState?> = flow {
        emitAll(storages.biometrics.data.map { it.bots[botUserId] }.distinctUntilChanged())
    }

    override suspend fun updateBotBiometricsState(
        botUserId: Long,
        update: (BotBiometricsState) -> BotBiometricsState,
    ): Either<BotStorageError, Unit> = storing {
        storages.biometrics.updateData { all ->
            val current = all.bots[botUserId] ?: BotBiometricsState(deviceId = newDeviceId())
            all.copy(bots = all.bots + (botUserId to update(current)))
        }
        Unit.right()
    }

    override fun botsWithBiometricState(): Flow<Set<Long>> = flow {
        emitAll(storages.biometrics.data.map { it.bots.keys }.distinctUntilChanged())
    }

    private fun SecureStorages.ownId(): String? {
        val me = store.state.value.options.myUserId
        return storages.entries.firstOrNull { it.value.userId == me }?.key
    }

    private fun SecureStorages.ownStorage(): SecureStorage? = ownId()?.let(storages::get)

    // Adapted from Telegram Android's BotStorage.getStoragesWithKey: the storages of accounts no longer signed in here.
    private fun SecureStorages.restorable(
        botUserId: Long,
        key: String,
    ): List<RestorableSecureStorage> {
        val active = accounts.activeAccounts.value.accounts.mapTo(HashSet()) { it.userId }
        return storages.entries
            .filter { it.value.userId !in active && it.value.bots[botUserId]?.containsKey(key) == true }
            .map { RestorableSecureStorage(it.key, it.value.userName, it.value.editedAt) }
    }

    private fun owner(): SecureStorageOwner? {
        val state = store.state.value
        val me = state.options.myUserId
        if (me == 0L) return null
        val user = state.peers.users[me]
        val name = listOfNotNull(user?.firstName, user?.lastName).filter { it.isNotEmpty() }.joinToString(" ")
        return SecureStorageOwner(me, name, Clock.System.now().toEpochMilliseconds())
    }

    private suspend inline fun <T> storing(block: () -> Either<BotStorageError, T>): Either<BotStorageError, T> = try {
        block()
    } catch (e: IOException) {
        Logger.e(e) { "A bot's storage failed" }
        BotStorageError.Unknown.left()
    }

    private suspend inline fun <T> secureStoring(block: () -> Either<BotStorageError, T>): Either<BotStorageError, T> =
        if (secure.isAvailable()) storing(block) else BotStorageError.Unsupported.left()

    @OptIn(ExperimentalUuidApi::class)
    private fun newStorageId(): String = Uuid.random().toString()

    @OptIn(ExperimentalUuidApi::class)
    private fun newDeviceId(): String = Uuid.random().toHexString()

    private companion object {
        // Copied from TelegramCore's maxBotStorageSize and WebUI's WebAppSecureStorage.maxKeyCount.
        const val MAX_BOT_STORAGE_SIZE = 5 * 1024 * 1024
        const val MAX_SECURE_STORAGE_KEYS = 10
    }
}
