package com.xbot.kotogram.core.telegram.themes

import arrow.core.Either
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.offsetContext
import com.xbot.kotogram.core.telegram.extensions.refreshedView
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.stateView
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.ChatThemeSet
import com.xbot.kotogram.core.telegram.store.ThemesAction
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.Background
import io.xbot.tdlib.api.BackgroundType
import io.xbot.tdlib.api.DeleteChatBackground
import io.xbot.tdlib.api.DeleteDefaultBackground
import io.xbot.tdlib.api.EmojiChatTheme
import io.xbot.tdlib.api.GetBackgroundUrl
import io.xbot.tdlib.api.GetGiftChatThemes
import io.xbot.tdlib.api.GetInstalledBackgrounds
import io.xbot.tdlib.api.GiftChatTheme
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's TelegramEngine.Themes, telegramWallpapers and UniqueGiftChatThemesContext.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultThemesRepository(
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : ThemesRepository {
    override val emojiChatThemes: StateFlow<List<EmojiChatTheme>> =
        store.stateView(scope) { it.themes.emojiChatThemes }

    override val defaultBackgrounds: StateFlow<DefaultBackgrounds> =
        store.stateView(scope) { it.themes.defaultBackgrounds }

    override fun installedBackgrounds(forDarkTheme: Boolean): Flow<List<Background>?> =
        store.refreshedView({ it.themes.installedBackgrounds[forDarkTheme] }) { loadInstalledBackgrounds(forDarkTheme) }

    override fun giftChatThemesContext(): PagedContext<GiftChatTheme, GiftChatThemes> = store.offsetContext(
        scope = scope,
        load = { client.request(GetGiftChatThemes(offset = it, limit = PAGE)) },
        items = GiftChatThemes::themes,
        nextOffset = GiftChatThemes::nextOffset,
        identity = { it.gift.id },
    ) {
        // Adapted from TelegramCore's _internal_setChatTheme: a gift's theme belongs to one chat at a time.
        on<ChatThemeSet> { set ->
            val changed = items.mapNotNull { theme ->
                val usedThemeChatId = when {
                    theme.gift.name == set.giftName -> set.chatId
                    theme.gift.usedThemeChatId == set.chatId -> 0
                    else -> return@mapNotNull null
                }
                CursorReactiveEvent.Updated(theme.copy(gift = theme.gift.copy(usedThemeChatId = usedThemeChatId)))
            }
            if (changed.isEmpty()) null else CursorReactiveEvent.Batch(changed)
        }
    }

    override suspend fun setChatTheme(
        chatId: Long,
        theme: InputChatTheme?,
    ): Either<TelegramError, Unit> = client.request(SetChatTheme(chatId = chatId, theme = theme)).map {
        store.dispatch(ChatThemeSet(chatId, (theme as? InputChatThemeGift)?.name))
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
            store.dispatch(ThemesAction.InstalledBackgroundRemoved(backgroundId))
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
            store.dispatch(ThemesAction.InstalledBackgroundsLoaded(forDarkTheme, installed.backgrounds))
        }
    }

    private companion object {
        const val PAGE = 50
    }
}
