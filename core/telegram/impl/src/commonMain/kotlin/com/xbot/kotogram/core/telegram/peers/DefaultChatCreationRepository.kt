package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ChatLocation
import io.xbot.tdlib.api.CreateBasicGroupChat
import io.xbot.tdlib.api.CreateNewBasicGroupChat
import io.xbot.tdlib.api.CreateNewSupergroupChat
import io.xbot.tdlib.api.CreatePrivateChat
import io.xbot.tdlib.api.CreateSupergroupChat
import io.xbot.tdlib.api.CreatedBasicGroupChat
import io.xbot.tdlib.api.DeleteChat
import io.xbot.tdlib.api.UpgradeBasicGroupChatToSupergroupChat

// Adapted from TelegramCore's CreateGroup, ChannelCreation, ConvertGroupToSupergroup and RemovePeerChat.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultChatCreationRepository(
    private val client: AccountClient,
) : ChatCreationRepository {
    override suspend fun createPrivateChat(
        userId: Long,
        force: Boolean,
    ): Either<TelegramError, Chat> = client.request(CreatePrivateChat(userId = userId, force = force))

    override suspend fun createBasicGroupChat(
        basicGroupId: Long,
        force: Boolean,
    ): Either<TelegramError, Chat> = client.request(CreateBasicGroupChat(basicGroupId = basicGroupId, force = force))

    override suspend fun createSupergroupChat(
        supergroupId: Long,
        force: Boolean,
    ): Either<TelegramError, Chat> = client.request(CreateSupergroupChat(supergroupId = supergroupId, force = force))

    override suspend fun createNewBasicGroupChat(
        userIds: List<Long>,
        title: String,
        messageAutoDeleteTime: Int,
    ): Either<TelegramError, CreatedBasicGroupChat> = client.request(
        CreateNewBasicGroupChat(userIds = userIds, title = title, messageAutoDeleteTime = messageAutoDeleteTime),
    )

    override suspend fun createNewSupergroupChat(
        title: String,
        isForum: Boolean,
        isChannel: Boolean,
        description: String,
        location: ChatLocation?,
        messageAutoDeleteTime: Int,
        forImport: Boolean,
    ): Either<TelegramError, Chat> = client.request(
        CreateNewSupergroupChat(
            title = title,
            isForum = isForum,
            isChannel = isChannel,
            description = description,
            location = location,
            messageAutoDeleteTime = messageAutoDeleteTime,
            forImport = forImport,
        ),
    )

    override suspend fun upgradeBasicGroupChatToSupergroupChat(chatId: Long): Either<TelegramError, Chat> =
        client.request(UpgradeBasicGroupChatToSupergroupChat(chatId = chatId))

    override suspend fun deleteChat(chatId: Long): Either<TelegramError, Unit> =
        client.request(DeleteChat(chatId = chatId)).map { }
}
