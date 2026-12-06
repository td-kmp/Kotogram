package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.CheckChatUsernameResult
import io.xbot.tdlib.api.PublicChatType

interface AddressNameRepository {
    suspend fun checkChatUsername(
        chatId: Long,
        username: String,
    ): Either<TelegramError, CheckChatUsernameResult>

    suspend fun setSupergroupUsername(
        supergroupId: Long,
        username: String,
    ): Either<TelegramError, Unit>

    suspend fun toggleSupergroupUsernameIsActive(
        supergroupId: Long,
        username: String,
        isActive: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun disableAllSupergroupUsernames(supergroupId: Long): Either<TelegramError, Unit>

    suspend fun reorderSupergroupActiveUsernames(
        supergroupId: Long,
        usernames: List<String>,
    ): Either<TelegramError, Unit>

    suspend fun getCreatedPublicChats(type: PublicChatType): Either<TelegramError, List<Long>>

    suspend fun checkCreatedPublicChatsLimit(type: PublicChatType): Either<TelegramError, Unit>

    suspend fun setUsername(username: String): Either<TelegramError, Unit>

    suspend fun toggleUsernameIsActive(
        username: String,
        isActive: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun reorderActiveUsernames(usernames: List<String>): Either<TelegramError, Unit>
}
