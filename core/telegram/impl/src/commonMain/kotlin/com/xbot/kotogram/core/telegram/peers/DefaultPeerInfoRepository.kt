package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.request
import io.xbot.tdlib.api.BackgroundType
import io.xbot.tdlib.api.ChatLocation
import io.xbot.tdlib.api.DeleteChatBackground
import io.xbot.tdlib.api.EmojiStatus
import io.xbot.tdlib.api.InputBackground
import io.xbot.tdlib.api.InputChatPhoto
import io.xbot.tdlib.api.InputChatTheme
import io.xbot.tdlib.api.SetChatAccentColor
import io.xbot.tdlib.api.SetChatBackground
import io.xbot.tdlib.api.SetChatDescription
import io.xbot.tdlib.api.SetChatEmojiStatus
import io.xbot.tdlib.api.SetChatLocation
import io.xbot.tdlib.api.SetChatPhoto
import io.xbot.tdlib.api.SetChatProfileAccentColor
import io.xbot.tdlib.api.SetChatTheme
import io.xbot.tdlib.api.SetChatTitle
import io.xbot.tdlib.client.TdClient

// Adapted from TelegramCore's UpdatePeerInfo and PeerPhotoUpdater, over TDLib's requests.
internal class DefaultPeerInfoRepository(
    private val client: TdClient,
) : PeerInfoRepository {
    override suspend fun setChatTitle(
        chatId: Long,
        title: String,
    ): Either<TelegramError, Unit> = client.request(SetChatTitle(chatId = chatId, title = title)).map { }

    override suspend fun setChatPhoto(
        chatId: Long,
        photo: InputChatPhoto?,
    ): Either<TelegramError, Unit> = client.request(SetChatPhoto(chatId = chatId, photo = photo)).map { }

    override suspend fun setChatDescription(
        chatId: Long,
        description: String,
    ): Either<TelegramError, Unit> = client.request(
        SetChatDescription(chatId = chatId, description = description),
    ).map { }

    override suspend fun setChatAccentColor(
        chatId: Long,
        accentColorId: Int,
        backgroundCustomEmojiId: Long,
    ): Either<TelegramError, Unit> = client.request(
        SetChatAccentColor(
            chatId = chatId,
            accentColorId = accentColorId,
            backgroundCustomEmojiId = backgroundCustomEmojiId,
        ),
    ).map { }

    override suspend fun setChatProfileAccentColor(
        chatId: Long,
        profileAccentColorId: Int,
        profileBackgroundCustomEmojiId: Long,
    ): Either<TelegramError, Unit> = client.request(
        SetChatProfileAccentColor(
            chatId = chatId,
            profileAccentColorId = profileAccentColorId,
            profileBackgroundCustomEmojiId = profileBackgroundCustomEmojiId,
        ),
    ).map { }

    override suspend fun setChatEmojiStatus(
        chatId: Long,
        emojiStatus: EmojiStatus?,
    ): Either<TelegramError, Unit> = client.request(
        SetChatEmojiStatus(chatId = chatId, emojiStatus = emojiStatus),
    ).map { }

    override suspend fun setChatBackground(
        chatId: Long,
        background: InputBackground?,
        type: BackgroundType?,
        darkThemeDimming: Int,
        onlyForSelf: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        SetChatBackground(
            chatId = chatId,
            background = background,
            type = type,
            darkThemeDimming = darkThemeDimming,
            onlyForSelf = onlyForSelf,
        ),
    ).map { }

    override suspend fun deleteChatBackground(
        chatId: Long,
        restorePrevious: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        DeleteChatBackground(chatId = chatId, restorePrevious = restorePrevious),
    ).map { }

    override suspend fun setChatTheme(
        chatId: Long,
        theme: InputChatTheme?,
    ): Either<TelegramError, Unit> = client.request(SetChatTheme(chatId = chatId, theme = theme)).map { }

    override suspend fun setChatLocation(
        chatId: Long,
        location: ChatLocation,
    ): Either<TelegramError, Unit> = client.request(SetChatLocation(chatId = chatId, location = location)).map { }
}
