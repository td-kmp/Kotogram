package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.ForumTopicIcon
import io.xbot.tdlib.api.ForumTopicInfo

interface ForumRepository {
    suspend fun createForumTopic(
        chatId: Long,
        name: String,
        icon: ForumTopicIcon,
    ): Either<TelegramError, ForumTopicInfo>

    suspend fun editForumTopic(
        chatId: Long,
        forumTopicId: Int,
        name: String,
        iconCustomEmojiId: Long?,
    ): Either<TelegramError, Unit>

    suspend fun setForumTopicClosed(
        chatId: Long,
        forumTopicId: Int,
        isClosed: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun setGeneralForumTopicHidden(
        chatId: Long,
        isHidden: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun toggleForumTopicPinned(
        chatId: Long,
        forumTopicId: Int,
        isPinned: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun setPinnedForumTopics(
        chatId: Long,
        forumTopicIds: List<Int>,
    ): Either<TelegramError, Unit>

    suspend fun removeForumTopic(
        chatId: Long,
        forumTopicId: Int,
    ): Either<TelegramError, Unit>
}
