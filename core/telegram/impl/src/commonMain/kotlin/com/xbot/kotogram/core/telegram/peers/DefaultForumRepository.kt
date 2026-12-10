package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.CreateForumTopic
import io.xbot.tdlib.api.DeleteForumTopic
import io.xbot.tdlib.api.EditForumTopic
import io.xbot.tdlib.api.ForumTopicIcon
import io.xbot.tdlib.api.ForumTopicInfo
import io.xbot.tdlib.api.SetPinnedForumTopics
import io.xbot.tdlib.api.ToggleForumTopicIsClosed
import io.xbot.tdlib.api.ToggleForumTopicIsPinned
import io.xbot.tdlib.api.ToggleGeneralForumTopicIsHidden

// Adapted from TelegramCore's forum topic functions in TelegramEngine.Peers.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultForumRepository(
    private val client: AccountClient,
) : ForumRepository {
    override suspend fun createForumTopic(
        chatId: Long,
        name: String,
        icon: ForumTopicIcon,
    ): Either<TelegramError, ForumTopicInfo> =
        client.request(CreateForumTopic(chatId = chatId, name = name, isNameImplicit = false, icon = icon))

    override suspend fun editForumTopic(
        chatId: Long,
        forumTopicId: Int,
        name: String,
        iconCustomEmojiId: Long?,
    ): Either<TelegramError, Unit> = client.request(
        EditForumTopic(
            chatId = chatId,
            forumTopicId = forumTopicId,
            name = name,
            editIconCustomEmoji = true,
            iconCustomEmojiId = iconCustomEmojiId ?: 0L,
        ),
    ).map { }

    override suspend fun setForumTopicClosed(
        chatId: Long,
        forumTopicId: Int,
        isClosed: Boolean,
    ): Either<TelegramError, Unit> {
        val request = ToggleForumTopicIsClosed(chatId = chatId, forumTopicId = forumTopicId, isClosed = isClosed)
        return client.request(request).map { }
    }

    override suspend fun setGeneralForumTopicHidden(
        chatId: Long,
        isHidden: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(ToggleGeneralForumTopicIsHidden(chatId = chatId, isHidden = isHidden)).map { }

    override suspend fun toggleForumTopicPinned(
        chatId: Long,
        forumTopicId: Int,
        isPinned: Boolean,
    ): Either<TelegramError, Unit> {
        val request = ToggleForumTopicIsPinned(chatId = chatId, forumTopicId = forumTopicId, isPinned = isPinned)
        return client.request(request).map { }
    }

    override suspend fun setPinnedForumTopics(
        chatId: Long,
        forumTopicIds: List<Int>,
    ): Either<TelegramError, Unit> =
        client.request(SetPinnedForumTopics(chatId = chatId, forumTopicIds = forumTopicIds)).map { }

    override suspend fun removeForumTopic(
        chatId: Long,
        forumTopicId: Int,
    ): Either<TelegramError, Unit> =
        client.request(DeleteForumTopic(chatId = chatId, forumTopicId = forumTopicId)).map { }
}
