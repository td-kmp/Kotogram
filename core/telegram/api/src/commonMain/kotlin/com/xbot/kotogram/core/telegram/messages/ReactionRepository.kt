package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.AddedReactions
import io.xbot.tdlib.api.AvailableReactions
import io.xbot.tdlib.api.EmojiReaction
import io.xbot.tdlib.api.MessageEffect
import io.xbot.tdlib.api.ReactionType
import kotlinx.coroutines.flow.StateFlow

@Suppress("TooManyFunctions")
interface ReactionRepository {
    val activeEmojiReactions: StateFlow<List<String>>

    val defaultReactionType: StateFlow<ReactionType?>

    val availableMessageEffects: StateFlow<AvailableMessageEffects?>

    suspend fun addMessageReaction(
        chatId: Long,
        messageId: Long,
        reactionType: ReactionType,
        isBig: Boolean,
        updateRecentReactions: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun removeMessageReaction(
        chatId: Long,
        messageId: Long,
        reactionType: ReactionType,
    ): Either<TelegramError, Unit>

    suspend fun setMessageReactions(
        chatId: Long,
        messageId: Long,
        reactionTypes: List<ReactionType>,
        isBig: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun getMessageAvailableReactions(
        chatId: Long,
        messageId: Long,
        rowSize: Int,
    ): Either<TelegramError, AvailableReactions>

    suspend fun getMessageAddedReactions(
        chatId: Long,
        messageId: Long,
        reactionType: ReactionType?,
        offset: String,
        limit: Int,
    ): Either<TelegramError, AddedReactions>

    suspend fun setDefaultReactionType(reactionType: ReactionType): Either<TelegramError, Unit>

    suspend fun getEmojiReaction(emoji: String): Either<TelegramError, EmojiReaction>

    suspend fun clearRecentReactions(): Either<TelegramError, Unit>

    suspend fun getMessageEffect(effectId: Long): Either<TelegramError, MessageEffect>
}
