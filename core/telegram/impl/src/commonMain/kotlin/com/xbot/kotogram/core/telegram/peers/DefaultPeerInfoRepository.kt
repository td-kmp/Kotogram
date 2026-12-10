package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.ChatLocation
import io.xbot.tdlib.api.EmojiStatus
import io.xbot.tdlib.api.GetProfileShareThemeBackdrops
import io.xbot.tdlib.api.InputChatPhoto
import io.xbot.tdlib.api.InputProfileShareTheme
import io.xbot.tdlib.api.ProfileShareThemeBackdrops
import io.xbot.tdlib.api.SetChatAccentColor
import io.xbot.tdlib.api.SetChatDescription
import io.xbot.tdlib.api.SetChatEmojiStatus
import io.xbot.tdlib.api.SetChatLocation
import io.xbot.tdlib.api.SetChatPhoto
import io.xbot.tdlib.api.SetChatProfileAccentColor
import io.xbot.tdlib.api.SetChatTitle
import io.xbot.tdlib.api.SetProfileShareTheme

// Adapted from TelegramCore's UpdatePeerInfo, PeerPhotoUpdater and ShareTheme, over TDLib's requests.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultPeerInfoRepository(
    private val client: AccountClient,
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

    override suspend fun setChatLocation(
        chatId: Long,
        location: ChatLocation,
    ): Either<TelegramError, Unit> = client.request(SetChatLocation(chatId = chatId, location = location)).map { }

    override suspend fun setProfileShareTheme(
        chatId: Long,
        theme: InputProfileShareTheme?,
    ): Either<TelegramError, Unit> = client.request(SetProfileShareTheme(chatId = chatId, theme = theme)).map { }

    override suspend fun getProfileShareThemeBackdrops(): Either<TelegramError, ProfileShareThemeBackdrops> =
        client.request(GetProfileShareThemeBackdrops)
}
