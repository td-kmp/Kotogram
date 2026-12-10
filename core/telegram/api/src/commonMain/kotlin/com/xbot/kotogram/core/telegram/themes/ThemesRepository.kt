package com.xbot.kotogram.core.telegram.themes

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.Background
import io.xbot.tdlib.api.BackgroundType
import io.xbot.tdlib.api.EmojiChatTheme
import io.xbot.tdlib.api.GiftChatTheme
import io.xbot.tdlib.api.GiftChatThemes
import io.xbot.tdlib.api.HttpUrl
import io.xbot.tdlib.api.InputBackground
import io.xbot.tdlib.api.InputChatTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

@Suppress("TooManyFunctions")
interface ThemesRepository {
    val emojiChatThemes: StateFlow<List<EmojiChatTheme>>

    val defaultBackgrounds: StateFlow<DefaultBackgrounds>

    fun installedBackgrounds(forDarkTheme: Boolean): Flow<Loadable<List<Background>>>

    fun giftChatThemesContext(): PagedContext<GiftChatTheme, GiftChatThemes>

    suspend fun setChatTheme(
        chatId: Long,
        theme: InputChatTheme?,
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

    suspend fun setDefaultBackground(
        background: InputBackground?,
        type: BackgroundType?,
        forDarkTheme: Boolean,
    ): Either<TelegramError, Background>

    suspend fun deleteDefaultBackground(forDarkTheme: Boolean): Either<TelegramError, Unit>

    suspend fun removeInstalledBackground(backgroundId: Long): Either<TelegramError, Unit>

    suspend fun resetInstalledBackgrounds(): Either<TelegramError, Unit>

    suspend fun searchBackground(name: String): Either<TelegramError, Background>

    suspend fun getBackgroundUrl(
        name: String,
        type: BackgroundType,
    ): Either<TelegramError, HttpUrl>
}
