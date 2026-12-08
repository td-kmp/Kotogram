package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.chatFolders
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.ChatFolder
import io.xbot.tdlib.api.ChatFolderInfo
import io.xbot.tdlib.api.CreateChatFolder
import io.xbot.tdlib.api.DeleteChatFolder
import io.xbot.tdlib.api.EditChatFolder
import io.xbot.tdlib.api.ReorderChatFolders
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's chat list filters in TelegramEngine.Peers, over TDLib's folders and counts.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultChatFolderRepository(
    store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : ChatFolderRepository {
    override val folders: StateFlow<ChatFolders?> = store.state
        .distinctUntilChanged { old, new ->
            old.chatLists.folders === new.chatLists.folders &&
                old.chatLists.unreadChatCounts === new.chatLists.unreadChatCounts &&
                old.chatLists.unreadMessageCounts === new.chatLists.unreadMessageCounts
        }
        .map { it.chatFolders() }
        .stateIn(scope, SharingStarted.Eagerly, store.state.value.chatFolders())

    override suspend fun createChatFolder(folder: ChatFolder): Either<TelegramError, ChatFolderInfo> =
        client.request(CreateChatFolder(folder = folder))

    override suspend fun editChatFolder(
        chatFolderId: Int,
        folder: ChatFolder,
    ): Either<TelegramError, ChatFolderInfo> =
        client.request(EditChatFolder(chatFolderId = chatFolderId, folder = folder))

    override suspend fun deleteChatFolder(
        chatFolderId: Int,
        leaveChatIds: List<Long>,
    ): Either<TelegramError, Unit> =
        client.request(DeleteChatFolder(chatFolderId = chatFolderId, leaveChatIds = leaveChatIds)).map { }

    override suspend fun reorderChatFolders(
        chatFolderIds: List<Int>,
        mainChatListPosition: Int,
    ): Either<TelegramError, Unit> = client.request(
        ReorderChatFolders(chatFolderIds = chatFolderIds, mainChatListPosition = mainChatListPosition),
    ).map { }
}
