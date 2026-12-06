package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import kotlinx.coroutines.flow.Flow

@Suppress("TooManyFunctions")
interface BotStorageRepository {
    suspend fun getBotStorageValue(
        botUserId: Long,
        key: String,
    ): Either<BotStorageError, String?>

    suspend fun setBotStorageValue(
        botUserId: Long,
        key: String,
        value: String?,
    ): Either<BotStorageError, Unit>

    suspend fun clearBotStorage(botUserId: Long): Either<BotStorageError, Unit>

    suspend fun getSecureStorageValue(
        botUserId: Long,
        key: String,
    ): Either<BotStorageError, SecureStorageValue>

    suspend fun setSecureStorageValue(
        botUserId: Long,
        key: String,
        value: String?,
    ): Either<BotStorageError, Unit>

    suspend fun clearSecureStorage(botUserId: Long): Either<BotStorageError, Unit>

    suspend fun checkSecureStorageRestoreAvailability(
        botUserId: Long,
        key: String,
    ): Either<BotStorageError, List<RestorableSecureStorage>>

    suspend fun transferSecureStorageValues(
        fromStorageId: String,
        botUserId: Long,
    ): Either<BotStorageError, Unit>

    fun botBiometricsState(botUserId: Long): Flow<BotBiometricsState?>

    suspend fun updateBotBiometricsState(
        botUserId: Long,
        update: (BotBiometricsState) -> BotBiometricsState,
    ): Either<BotStorageError, Unit>

    fun botsWithBiometricState(): Flow<Set<Long>>
}
