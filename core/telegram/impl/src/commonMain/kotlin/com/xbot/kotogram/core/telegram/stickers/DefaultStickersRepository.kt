package com.xbot.kotogram.core.telegram.stickers

import arrow.core.Either
import arrow.core.raise.either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.stateView
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AddFavoriteSticker
import io.xbot.tdlib.api.AddRecentSticker
import io.xbot.tdlib.api.AddSavedAnimation
import io.xbot.tdlib.api.Animation
import io.xbot.tdlib.api.ChangeStickerSet
import io.xbot.tdlib.api.ChatTypePrivate
import io.xbot.tdlib.api.ClearRecentStickers
import io.xbot.tdlib.api.EmojiCategories
import io.xbot.tdlib.api.EmojiCategoryType
import io.xbot.tdlib.api.EmojiKeywords
import io.xbot.tdlib.api.GetArchivedStickerSets
import io.xbot.tdlib.api.GetEmojiCategories
import io.xbot.tdlib.api.GetFavoriteStickers
import io.xbot.tdlib.api.GetInlineQueryResults
import io.xbot.tdlib.api.GetInstalledStickerSets
import io.xbot.tdlib.api.GetRecentStickers
import io.xbot.tdlib.api.GetSavedAnimations
import io.xbot.tdlib.api.GetStickerSet
import io.xbot.tdlib.api.GetStickers
import io.xbot.tdlib.api.GetTrendingStickerSets
import io.xbot.tdlib.api.InlineQueryResults
import io.xbot.tdlib.api.InputFile
import io.xbot.tdlib.api.RemoveFavoriteSticker
import io.xbot.tdlib.api.RemoveRecentSticker
import io.xbot.tdlib.api.RemoveSavedAnimation
import io.xbot.tdlib.api.ReorderInstalledStickerSets
import io.xbot.tdlib.api.SearchEmojis
import io.xbot.tdlib.api.SearchPublicChat
import io.xbot.tdlib.api.SearchStickers
import io.xbot.tdlib.api.Sticker
import io.xbot.tdlib.api.StickerSet
import io.xbot.tdlib.api.StickerSetInfo
import io.xbot.tdlib.api.StickerSets
import io.xbot.tdlib.api.StickerType
import io.xbot.tdlib.api.TrendingStickerSets
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's TelegramEngine.Stickers: TDLib's lists as views, asked again when their ids change.
@Suppress("TooManyFunctions")
@OptIn(ExperimentalCoroutinesApi::class)
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultStickersRepository(
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : StickersRepository {
    override val recentStickers: StateFlow<List<Sticker>> = refreshed({ it.stickers.recentStickerIds }) {
        client.request(GetRecentStickers(isAttached = false)).map { it.stickers }
    }

    override val favoriteStickers: StateFlow<List<Sticker>> = refreshed({ it.stickers.favoriteStickerIds }) {
        client.request(GetFavoriteStickers).map { it.stickers }
    }

    override val savedAnimations: StateFlow<List<Animation>> = refreshed({ it.stickers.savedAnimationIds }) {
        client.request(GetSavedAnimations).map { it.animations }
    }

    override val diceEmojis: StateFlow<List<String>> = store.stateView(scope) { it.stickers.diceEmojis }

    override val animationSearchParameters: StateFlow<AnimationSearchParameters?> = store.state
        .map { it.stickers.animationSearchParameters }
        .distinctUntilChanged { old, new -> old === new }
        .map { it?.let { parameters -> AnimationSearchParameters(parameters.provider, parameters.emojis) } }
        .stateIn(scope, SharingStarted.Eagerly, null)

    override fun installedStickerSets(stickerType: StickerType): Flow<List<StickerSetInfo>> = store.state
        .map { it.stickers.installedStickerSetIds[stickerType] }
        .distinctUntilChanged()
        .mapLatest { client.request(GetInstalledStickerSets(stickerType)).getOrNull()?.sets }
        .filterNotNull()

    override fun trendingStickerSets(stickerType: StickerType): Flow<TrendingStickerSets?> =
        store.view { it.stickers.trendingStickerSets[stickerType] }

    override suspend fun getStickerSet(setId: Long): Either<TelegramError, StickerSet> =
        client.request(GetStickerSet(setId = setId))

    override suspend fun getStickers(
        stickerType: StickerType,
        query: String,
        limit: Int,
        chatId: Long,
    ): Either<TelegramError, List<Sticker>> =
        client.request(GetStickers(stickerType = stickerType, query = query, limit = limit, chatId = chatId))
            .map { it.stickers }

    override suspend fun searchStickers(
        stickerType: StickerType,
        emojis: String,
        query: String,
        inputLanguageCodes: List<String>,
        offset: Int,
        limit: Int,
    ): Either<TelegramError, List<Sticker>> = client.request(
        SearchStickers(
            stickerType = stickerType,
            emojis = emojis,
            query = query,
            inputLanguageCodes = inputLanguageCodes,
            offset = offset,
            limit = limit,
        ),
    ).map { it.stickers }

    override suspend fun getTrendingStickerSets(
        stickerType: StickerType,
        offset: Int,
        limit: Int,
    ): Either<TelegramError, TrendingStickerSets> =
        client.request(GetTrendingStickerSets(stickerType = stickerType, offset = offset, limit = limit))

    override suspend fun getArchivedStickerSets(
        stickerType: StickerType,
        offsetStickerSetId: Long,
        limit: Int,
    ): Either<TelegramError, StickerSets> = client.request(
        GetArchivedStickerSets(stickerType = stickerType, offsetStickerSetId = offsetStickerSetId, limit = limit),
    )

    override suspend fun changeStickerSet(
        setId: Long,
        isInstalled: Boolean,
        isArchived: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(ChangeStickerSet(setId = setId, isInstalled = isInstalled, isArchived = isArchived)).map { }

    override suspend fun reorderInstalledStickerSets(
        stickerType: StickerType,
        stickerSetIds: List<Long>,
    ): Either<TelegramError, Unit> =
        client.request(ReorderInstalledStickerSets(stickerType = stickerType, stickerSetIds = stickerSetIds)).map { }

    override suspend fun addRecentSticker(sticker: InputFile): Either<TelegramError, List<Sticker>> =
        client.request(AddRecentSticker(isAttached = false, sticker = sticker)).map { it.stickers }

    override suspend fun removeRecentSticker(sticker: InputFile): Either<TelegramError, Unit> =
        client.request(RemoveRecentSticker(isAttached = false, sticker = sticker)).map { }

    override suspend fun clearRecentStickers(): Either<TelegramError, Unit> =
        client.request(ClearRecentStickers(isAttached = false)).map { }

    override suspend fun addFavoriteSticker(sticker: InputFile): Either<TelegramError, Unit> =
        client.request(AddFavoriteSticker(sticker = sticker)).map { }

    override suspend fun removeFavoriteSticker(sticker: InputFile): Either<TelegramError, Unit> =
        client.request(RemoveFavoriteSticker(sticker = sticker)).map { }

    override suspend fun searchEmojis(
        text: String,
        inputLanguageCodes: List<String>,
    ): Either<TelegramError, EmojiKeywords> =
        client.request(SearchEmojis(text = text, inputLanguageCodes = inputLanguageCodes))

    override suspend fun getEmojiCategories(type: EmojiCategoryType?): Either<TelegramError, EmojiCategories> =
        client.request(GetEmojiCategories(type = type))

    override suspend fun addSavedAnimation(animation: InputFile): Either<TelegramError, Unit> =
        client.request(AddSavedAnimation(animation = animation)).map { }

    override suspend fun removeSavedAnimation(animation: InputFile): Either<TelegramError, Unit> =
        client.request(RemoveSavedAnimation(animation = animation)).map { }

    // Adapted from TelegramCore's searchGifs: the inline results of the GIF bot TDLib's option names.
    override suspend fun searchGifs(
        chatId: Long,
        query: String,
        offset: String,
    ): Either<TelegramError, InlineQueryResults> = either {
        val username = store.state.value.options.animationSearchBotUsername
        if (username.isEmpty()) raise(TelegramError.NotFound)
        val bot = client.request(SearchPublicChat(username = username)).bind()
        val botUserId = (bot.type as? ChatTypePrivate)?.userId ?: raise(TelegramError.NotFound)
        client.request(GetInlineQueryResults(botUserId = botUserId, chatId = chatId, query = query, offset = offset))
            .bind()
    }

    private fun <T> refreshed(
        ids: (AccountState) -> List<Int>?,
        load: suspend () -> Either<TelegramError, List<T>>,
    ): StateFlow<List<T>> = store.state
        .map(ids)
        .distinctUntilChanged()
        .mapLatest { load().getOrNull() }
        .filterNotNull()
        .stateIn(scope, SharingStarted.Eagerly, [])
}
