package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.ChatFolder
import io.xbot.tdlib.api.ChatFolderInfo
import kotlinx.coroutines.flow.StateFlow

interface ChatFolderRepository {
    val folders: StateFlow<ChatFolders?>

    suspend fun createChatFolder(folder: ChatFolder): Either<TelegramError, ChatFolderInfo>

    suspend fun editChatFolder(
        chatFolderId: Int,
        folder: ChatFolder,
    ): Either<TelegramError, ChatFolderInfo>

    suspend fun deleteChatFolder(
        chatFolderId: Int,
        leaveChatIds: List<Long> = [],
    ): Either<TelegramError, Unit>

    suspend fun reorderChatFolders(
        chatFolderIds: List<Int>,
        mainChatListPosition: Int,
    ): Either<TelegramError, Unit>
}
