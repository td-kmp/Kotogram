package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.CheckChatUsername
import io.xbot.tdlib.api.CheckChatUsernameResult
import io.xbot.tdlib.api.CheckCreatedPublicChatsLimit
import io.xbot.tdlib.api.DisableAllSupergroupUsernames
import io.xbot.tdlib.api.GetCreatedPublicChats
import io.xbot.tdlib.api.PublicChatType
import io.xbot.tdlib.api.ReorderActiveUsernames
import io.xbot.tdlib.api.ReorderSupergroupActiveUsernames
import io.xbot.tdlib.api.SetSupergroupUsername
import io.xbot.tdlib.api.SetUsername
import io.xbot.tdlib.api.ToggleSupergroupUsernameIsActive
import io.xbot.tdlib.api.ToggleUsernameIsActive

// Adapted from TelegramCore's AddressNames: the account's and supergroups' usernames.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultAddressNameRepository(
    private val client: AccountClient,
) : AddressNameRepository {
    override suspend fun checkChatUsername(
        chatId: Long,
        username: String,
    ): Either<TelegramError, CheckChatUsernameResult> = client.request(
        CheckChatUsername(chatId = chatId, username = username),
    )

    override suspend fun setSupergroupUsername(
        supergroupId: Long,
        username: String,
    ): Either<TelegramError, Unit> = client.request(
        SetSupergroupUsername(supergroupId = supergroupId, username = username),
    ).map { }

    override suspend fun toggleSupergroupUsernameIsActive(
        supergroupId: Long,
        username: String,
        isActive: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleSupergroupUsernameIsActive(supergroupId = supergroupId, username = username, isActive = isActive),
    ).map { }

    override suspend fun disableAllSupergroupUsernames(supergroupId: Long): Either<TelegramError, Unit> =
        client.request(DisableAllSupergroupUsernames(supergroupId = supergroupId)).map { }

    override suspend fun reorderSupergroupActiveUsernames(
        supergroupId: Long,
        usernames: List<String>,
    ): Either<TelegramError, Unit> = client.request(
        ReorderSupergroupActiveUsernames(supergroupId = supergroupId, usernames = usernames),
    ).map { }

    override suspend fun getCreatedPublicChats(type: PublicChatType): Either<TelegramError, List<Long>> =
        client.request(GetCreatedPublicChats(type = type)).map { it.chatIds }

    override suspend fun checkCreatedPublicChatsLimit(type: PublicChatType): Either<TelegramError, Unit> =
        client.request(CheckCreatedPublicChatsLimit(type = type)).map { }

    override suspend fun setUsername(username: String): Either<TelegramError, Unit> =
        client.request(SetUsername(username = username)).map { }

    override suspend fun toggleUsernameIsActive(
        username: String,
        isActive: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleUsernameIsActive(username = username, isActive = isActive),
    ).map { }

    override suspend fun reorderActiveUsernames(usernames: List<String>): Either<TelegramError, Unit> =
        client.request(ReorderActiveUsernames(usernames = usernames)).map { }
}
