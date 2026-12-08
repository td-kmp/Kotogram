package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.PeersState
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ChatTypeSecret
import io.xbot.tdlib.api.CloseSecretChat
import io.xbot.tdlib.api.CreateNewSecretChat
import io.xbot.tdlib.api.CreateSecretChat
import io.xbot.tdlib.api.SecretChat
import io.xbot.tdlib.api.SecretChatStateClosed
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// Adapted from TelegramCore's secret chats in TelegramEngine.Peers, over TDLib's secret chats.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultSecretChatRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : SecretChatRepository {
    override fun secretChat(secretChatId: Int): Flow<SecretChat?> = store.view { it.peers.secretChats[secretChatId] }

    // Adapted from TelegramCore's mostRecentSecretChat: the user's open secret chat highest in a chat list.
    override fun mostRecentSecretChat(userId: Long): Flow<SecretChat?> = store.state
        .map { it.peers }
        .distinctUntilChanged { old, new -> old.chats === new.chats && old.secretChats === new.secretChats }
        .map { it.mostRecentSecretChat(userId) }
        .distinctUntilChanged()

    override suspend fun createNewSecretChat(userId: Long): Either<TelegramError, Chat> =
        client.request(CreateNewSecretChat(userId = userId))

    override suspend fun createSecretChat(secretChatId: Int): Either<TelegramError, Chat> =
        client.request(CreateSecretChat(secretChatId = secretChatId))

    override suspend fun closeSecretChat(secretChatId: Int): Either<TelegramError, Unit> =
        client.request(CloseSecretChat(secretChatId = secretChatId)).map { }
}

private fun PeersState.mostRecentSecretChat(userId: Long): SecretChat? = chats.values
    .mapNotNull { chat ->
        val secretChat = (chat.type as? ChatTypeSecret)?.let { secretChats[it.secretChatId] }
        val order = chat.positions.maxOfOrNull { it.order } ?: 0L
        secretChat?.takeIf { it.userId == userId && it.state != SecretChatStateClosed && order > 0 }?.to(order)
    }
    .maxByOrNull { it.second }
    ?.first
