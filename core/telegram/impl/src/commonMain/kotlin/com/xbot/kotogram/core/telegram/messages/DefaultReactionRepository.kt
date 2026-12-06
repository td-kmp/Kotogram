package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.AddMessageReaction
import io.xbot.tdlib.api.AddPendingPaidMessageReaction
import io.xbot.tdlib.api.AddedReactions
import io.xbot.tdlib.api.AvailableReactions
import io.xbot.tdlib.api.ClearRecentReactions
import io.xbot.tdlib.api.CommitPendingPaidMessageReactions
import io.xbot.tdlib.api.EmojiReaction
import io.xbot.tdlib.api.GetChatAvailablePaidMessageReactionSenders
import io.xbot.tdlib.api.GetEmojiReaction
import io.xbot.tdlib.api.GetMessageAddedReactions
import io.xbot.tdlib.api.GetMessageAvailableReactions
import io.xbot.tdlib.api.GetMessageEffect
import io.xbot.tdlib.api.MessageEffect
import io.xbot.tdlib.api.MessageSenders
import io.xbot.tdlib.api.PaidReactionType
import io.xbot.tdlib.api.ReactionType
import io.xbot.tdlib.api.RemoveMessageReaction
import io.xbot.tdlib.api.RemovePendingPaidMessageReactions
import io.xbot.tdlib.api.SetDefaultReactionType
import io.xbot.tdlib.api.SetMessageReactions
import io.xbot.tdlib.api.SetPaidMessageReactionType
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's reactions in TelegramEngine.Messages and Stickers, over TDLib's reaction requests.
@Suppress("TooManyFunctions")
internal class DefaultReactionRepository(
    store: AccountStore,
    instance: TdlibInstance,
    private val client: TdClient,
) : ReactionRepository {
    override val activeEmojiReactions: StateFlow<List<String>> = store.state
        .map { it.reactions.activeEmojiReactions }
        .distinctUntilChanged { old, new -> old === new }
        .stateIn(instance.scope, SharingStarted.Eagerly, store.state.value.reactions.activeEmojiReactions)

    override val defaultReactionType: StateFlow<ReactionType?> = store.state
        .map { it.reactions.defaultReactionType }
        .distinctUntilChanged { old, new -> old === new }
        .stateIn(instance.scope, SharingStarted.Eagerly, store.state.value.reactions.defaultReactionType)

    override val availableMessageEffects: StateFlow<AvailableMessageEffects?> = store.state
        .map { it.reactions.availableMessageEffects }
        .distinctUntilChanged { old, new -> old === new }
        .map { it?.let { effects -> AvailableMessageEffects(effects.reactionEffectIds, effects.stickerEffectIds) } }
        .stateIn(instance.scope, SharingStarted.Eagerly, null)

    override val defaultPaidReactionType: StateFlow<PaidReactionType?> = store.state
        .map { it.reactions.defaultPaidReactionType }
        .distinctUntilChanged { old, new -> old === new }
        .stateIn(instance.scope, SharingStarted.Eagerly, store.state.value.reactions.defaultPaidReactionType)

    override suspend fun addMessageReaction(
        chatId: Long,
        messageId: Long,
        reactionType: ReactionType,
        isBig: Boolean,
        updateRecentReactions: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        AddMessageReaction(
            chatId = chatId,
            messageId = messageId,
            reactionType = reactionType,
            isBig = isBig,
            updateRecentReactions = updateRecentReactions,
        ),
    ).map { }

    override suspend fun removeMessageReaction(
        chatId: Long,
        messageId: Long,
        reactionType: ReactionType,
    ): Either<TelegramError, Unit> = client.request(
        RemoveMessageReaction(chatId = chatId, messageId = messageId, reactionType = reactionType),
    ).map { }

    override suspend fun setMessageReactions(
        chatId: Long,
        messageId: Long,
        reactionTypes: List<ReactionType>,
        isBig: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        SetMessageReactions(chatId = chatId, messageId = messageId, reactionTypes = reactionTypes, isBig = isBig),
    ).map { }

    override suspend fun getMessageAvailableReactions(
        chatId: Long,
        messageId: Long,
        rowSize: Int,
    ): Either<TelegramError, AvailableReactions> =
        client.request(GetMessageAvailableReactions(chatId = chatId, messageId = messageId, rowSize = rowSize))

    override suspend fun getMessageAddedReactions(
        chatId: Long,
        messageId: Long,
        reactionType: ReactionType?,
        offset: String,
        limit: Int,
    ): Either<TelegramError, AddedReactions> = client.request(
        GetMessageAddedReactions(
            chatId = chatId,
            messageId = messageId,
            reactionType = reactionType,
            offset = offset,
            limit = limit,
        ),
    )

    override suspend fun setDefaultReactionType(reactionType: ReactionType): Either<TelegramError, Unit> =
        client.request(SetDefaultReactionType(reactionType = reactionType)).map { }

    override suspend fun getEmojiReaction(emoji: String): Either<TelegramError, EmojiReaction> =
        client.request(GetEmojiReaction(emoji = emoji))

    override suspend fun clearRecentReactions(): Either<TelegramError, Unit> =
        client.request(ClearRecentReactions).map { }

    override suspend fun getMessageEffect(effectId: Long): Either<TelegramError, MessageEffect> =
        client.request(GetMessageEffect(effectId = effectId))

    override suspend fun addPendingPaidMessageReaction(
        chatId: Long,
        messageId: Long,
        starCount: Long,
        type: PaidReactionType?,
    ): Either<TelegramError, Unit> = client.request(
        AddPendingPaidMessageReaction(chatId = chatId, messageId = messageId, starCount = starCount, type = type),
    ).map { }

    override suspend fun commitPendingPaidMessageReactions(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, Unit> = client.request(
        CommitPendingPaidMessageReactions(chatId = chatId, messageId = messageId),
    ).map { }

    override suspend fun removePendingPaidMessageReactions(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, Unit> = client.request(
        RemovePendingPaidMessageReactions(chatId = chatId, messageId = messageId),
    ).map { }

    override suspend fun setPaidMessageReactionType(
        chatId: Long,
        messageId: Long,
        type: PaidReactionType,
    ): Either<TelegramError, Unit> = client.request(
        SetPaidMessageReactionType(chatId = chatId, messageId = messageId, type = type),
    ).map { }

    override suspend fun getChatAvailablePaidMessageReactionSenders(
        chatId: Long,
    ): Either<TelegramError, MessageSenders> =
        client.request(GetChatAvailablePaidMessageReactionSenders(chatId = chatId))
}
