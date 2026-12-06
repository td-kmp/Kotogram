package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.ChatLocation
import io.xbot.tdlib.api.EmojiStatus
import io.xbot.tdlib.api.InputChatPhoto
import io.xbot.tdlib.api.InputProfileShareTheme
import io.xbot.tdlib.api.ProfileShareThemeBackdrops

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

    suspend fun setChatLocation(
        chatId: Long,
        location: ChatLocation,
    ): Either<TelegramError, Unit>

    suspend fun setProfileShareTheme(
        chatId: Long,
        theme: InputProfileShareTheme?,
    ): Either<TelegramError, Unit>

    suspend fun getProfileShareThemeBackdrops(): Either<TelegramError, ProfileShareThemeBackdrops>
}
