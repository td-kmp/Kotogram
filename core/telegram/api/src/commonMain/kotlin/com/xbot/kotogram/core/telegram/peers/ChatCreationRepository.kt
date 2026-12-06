package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ChatLocation
import io.xbot.tdlib.api.CreatedBasicGroupChat

interface ChatCreationRepository {
    suspend fun createPrivateChat(
        userId: Long,
        force: Boolean,
    ): Either<TelegramError, Chat>

    suspend fun createBasicGroupChat(
        basicGroupId: Long,
        force: Boolean,
    ): Either<TelegramError, Chat>

    suspend fun createSupergroupChat(
        supergroupId: Long,
        force: Boolean,
    ): Either<TelegramError, Chat>

    suspend fun createNewBasicGroupChat(
        userIds: List<Long>,
        title: String,
        messageAutoDeleteTime: Int,
    ): Either<TelegramError, CreatedBasicGroupChat>

    @Suppress("LongParameterList")
    suspend fun createNewSupergroupChat(
        title: String,
        isForum: Boolean,
        isChannel: Boolean,
        description: String,
        location: ChatLocation?,
        messageAutoDeleteTime: Int,
        forImport: Boolean,
    ): Either<TelegramError, Chat>

    suspend fun upgradeBasicGroupChatToSupergroupChat(chatId: Long): Either<TelegramError, Chat>

    suspend fun deleteChat(chatId: Long): Either<TelegramError, Unit>
}
