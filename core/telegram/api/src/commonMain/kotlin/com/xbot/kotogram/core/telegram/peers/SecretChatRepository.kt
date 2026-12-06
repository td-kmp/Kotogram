package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.SecretChat
import kotlinx.coroutines.flow.Flow

interface SecretChatRepository {
    fun secretChat(secretChatId: Int): Flow<SecretChat?>

    fun mostRecentSecretChat(userId: Long): Flow<SecretChat?>

    suspend fun createNewSecretChat(userId: Long): Either<TelegramError, Chat>

    suspend fun createSecretChat(secretChatId: Int): Either<TelegramError, Chat>

    suspend fun closeSecretChat(secretChatId: Int): Either<TelegramError, Unit>
}
