package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.BackgroundType
import io.xbot.tdlib.api.ChatLocation
import io.xbot.tdlib.api.EmojiStatus
import io.xbot.tdlib.api.InputBackground
import io.xbot.tdlib.api.InputChatPhoto
import io.xbot.tdlib.api.InputChatTheme

interface PeerInfoRepository {
    suspend fun setChatTitle(
        chatId: Long,
        title: String,
    ): Either<TelegramError, Unit>

    suspend fun setChatPhoto(
        chatId: Long,
        photo: InputChatPhoto?,
    ): Either<TelegramError, Unit>

    suspend fun setChatDescription(
        chatId: Long,
        description: String,
    ): Either<TelegramError, Unit>

    suspend fun setChatAccentColor(
        chatId: Long,
        accentColorId: Int,
        backgroundCustomEmojiId: Long,
    ): Either<TelegramError, Unit>

    suspend fun setChatProfileAccentColor(
        chatId: Long,
        profileAccentColorId: Int,
        profileBackgroundCustomEmojiId: Long,
    ): Either<TelegramError, Unit>

    suspend fun setChatEmojiStatus(
        chatId: Long,
        emojiStatus: EmojiStatus?,
    ): Either<TelegramError, Unit>

    suspend fun setChatBackground(
        chatId: Long,
        background: InputBackground?,
        type: BackgroundType?,
        darkThemeDimming: Int,
        onlyForSelf: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun deleteChatBackground(
        chatId: Long,
        restorePrevious: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun setChatTheme(
        chatId: Long,
        theme: InputChatTheme?,
    ): Either<TelegramError, Unit>

    suspend fun setChatLocation(
        chatId: Long,
        location: ChatLocation,
    ): Either<TelegramError, Unit>
}
