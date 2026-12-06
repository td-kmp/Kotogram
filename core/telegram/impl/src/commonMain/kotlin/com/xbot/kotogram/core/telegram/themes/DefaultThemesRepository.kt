package com.xbot.kotogram.core.telegram.themes

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.appending
import com.xbot.kotogram.core.telegram.extensions.refreshedView
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.settingTheme
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.PageLoader
import com.xbot.kotogram.core.telegram.store.ThemesState
import io.xbot.tdlib.api.Background
import io.xbot.tdlib.api.BackgroundType
import io.xbot.tdlib.api.DeleteChatBackground
import io.xbot.tdlib.api.DeleteDefaultBackground
import io.xbot.tdlib.api.EmojiChatTheme
import io.xbot.tdlib.api.GetBackgroundUrl
import io.xbot.tdlib.api.GetGiftChatThemes
import io.xbot.tdlib.api.GetInstalledBackgrounds
import io.xbot.tdlib.api.GiftChatThemes
import io.xbot.tdlib.api.HttpUrl
import io.xbot.tdlib.api.InputBackground
import io.xbot.tdlib.api.InputChatTheme
import io.xbot.tdlib.api.InputChatThemeGift
import io.xbot.tdlib.api.RemoveInstalledBackground
import io.xbot.tdlib.api.ResetInstalledBackgrounds
import io.xbot.tdlib.api.SearchBackground
import io.xbot.tdlib.api.SetChatBackground
import io.xbot.tdlib.api.SetChatTheme
import io.xbot.tdlib.api.SetDefaultBackground
import io.xbot.tdlib.client.TdClient
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's TelegramEngine.Themes, telegramWallpapers and UniqueGiftChatThemesContext.
@Suppress("TooManyFunctions")
internal class DefaultThemesRepository(
    private val store: AccountStore,
    private val instance: TdlibInstance,
    private val client: TdClient,
) : ThemesRepository {
    private val giftThemes = PageLoader(
        store = store,
        pages = { it.themes.giftChatThemes },
        withPages = { state, pages -> state.copy(themes = state.themes.copy(giftChatThemes = pages)) },
        nextOffset = GiftChatThemes::nextOffset,
        appending = GiftChatThemes::appending,
    ) { _, offset -> client.request(GetGiftChatThemes(offset = offset, limit = PAGE)) }

    override val emojiChatThemes: StateFlow<List<EmojiChatTheme>> = view { it.themes.emojiChatThemes }

    override val defaultBackgrounds: StateFlow<DefaultBackgrounds> = view { it.themes.defaultBackgrounds }

    override fun installedBackgrounds(forDarkTheme: Boolean): Flow<List<Background>?> =
        store.refreshedView({ it.themes.installedBackgrounds[forDarkTheme] }) { loadInstalledBackgrounds(forDarkTheme) }

    override fun giftChatThemes(): Flow<GiftChatThemes?> = giftThemes.view(Unit)

    override suspend fun loadMoreGiftChatThemes(): Either<TelegramError, Boolean> = giftThemes.loadMore(Unit)

    override suspend fun setChatTheme(
        chatId: Long,
        theme: InputChatTheme?,
    ): Either<TelegramError, Unit> = client.request(SetChatTheme(chatId = chatId, theme = theme)).map {
        val giftName = (theme as? InputChatThemeGift)?.name
        giftThemes.edit { _, themes -> themes.settingTheme(chatId, giftName) }
    }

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

    override suspend fun setDefaultBackground(
        background: InputBackground?,
        type: BackgroundType?,
        forDarkTheme: Boolean,
    ): Either<TelegramError, Background> = client.request(
        SetDefaultBackground(background = background, type = type, forDarkTheme = forDarkTheme),
    ).onRight { reloadInstalledBackgrounds() }

    override suspend fun deleteDefaultBackground(forDarkTheme: Boolean): Either<TelegramError, Unit> =
        client.request(DeleteDefaultBackground(forDarkTheme = forDarkTheme)).map { reloadInstalledBackgrounds() }

    override suspend fun removeInstalledBackground(backgroundId: Long): Either<TelegramError, Unit> =
        client.request(RemoveInstalledBackground(backgroundId = backgroundId)).map {
            edit { themes ->
                val installed = themes.installedBackgrounds.mapValues { entry ->
                    entry.value.filter { it.id != backgroundId }
                }
                themes.copy(installedBackgrounds = installed.toPersistentMap())
            }
        }

    override suspend fun resetInstalledBackgrounds(): Either<TelegramError, Unit> =
        client.request(ResetInstalledBackgrounds).map { reloadInstalledBackgrounds() }

    override suspend fun searchBackground(name: String): Either<TelegramError, Background> =
        client.request(SearchBackground(name = name))

    override suspend fun getBackgroundUrl(
        name: String,
        type: BackgroundType,
    ): Either<TelegramError, HttpUrl> = client.request(GetBackgroundUrl(name = name, type = type))

    // Workaround: TDLib orders installed backgrounds by the default ones and their themes, so its order is asked again.
    private suspend fun reloadInstalledBackgrounds() {
        for (forDarkTheme in store.state.value.themes.installedBackgrounds.keys) loadInstalledBackgrounds(forDarkTheme)
    }

    private suspend fun loadInstalledBackgrounds(forDarkTheme: Boolean) {
        client.request(GetInstalledBackgrounds(forDarkTheme = forDarkTheme)).onRight { installed ->
            edit {
                it.copy(installedBackgrounds = it.installedBackgrounds.putting(forDarkTheme, installed.backgrounds))
            }
        }
    }

    private fun <T> view(read: (AccountState) -> T): StateFlow<T> = store.state
        .map(read)
        .distinctUntilChanged { old, new -> old === new }
        .stateIn(instance.scope, SharingStarted.Eagerly, read(store.state.value))

    private fun edit(transform: (ThemesState) -> ThemesState) = store.update { it.copy(themes = transform(it.themes)) }

    private companion object {
        const val PAGE = 50
    }
}
