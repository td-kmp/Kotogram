package com.xbot.kotogram.core.telegram.stickers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.Animation
import io.xbot.tdlib.api.EmojiCategories
import io.xbot.tdlib.api.EmojiCategoryType
import io.xbot.tdlib.api.EmojiKeywords
import io.xbot.tdlib.api.InlineQueryResults
import io.xbot.tdlib.api.InputFile
import io.xbot.tdlib.api.Sticker
import io.xbot.tdlib.api.StickerSet
import io.xbot.tdlib.api.StickerSetInfo
import io.xbot.tdlib.api.StickerSets
import io.xbot.tdlib.api.StickerType
import io.xbot.tdlib.api.TrendingStickerSets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

@Suppress("TooManyFunctions")
interface StickersRepository {
    val recentStickers: StateFlow<List<Sticker>>

    val favoriteStickers: StateFlow<List<Sticker>>

    val savedAnimations: StateFlow<List<Animation>>

    val diceEmojis: StateFlow<List<String>>

    val animationSearchParameters: StateFlow<AnimationSearchParameters?>

    fun installedStickerSets(stickerType: StickerType): Flow<List<StickerSetInfo>>

    fun trendingStickerSets(stickerType: StickerType): Flow<TrendingStickerSets?>

    suspend fun getStickerSet(setId: Long): Either<TelegramError, StickerSet>

    suspend fun getStickers(
        stickerType: StickerType,
        query: String,
        limit: Int,
        chatId: Long,
    ): Either<TelegramError, List<Sticker>>

    @Suppress("LongParameterList")
    suspend fun searchStickers(
        stickerType: StickerType,
        emojis: String,
        query: String,
        inputLanguageCodes: List<String>,
        offset: Int,
        limit: Int,
    ): Either<TelegramError, List<Sticker>>

    suspend fun getTrendingStickerSets(
        stickerType: StickerType,
        offset: Int,
        limit: Int,
    ): Either<TelegramError, TrendingStickerSets>

    suspend fun getArchivedStickerSets(
        stickerType: StickerType,
        offsetStickerSetId: Long,
        limit: Int,
    ): Either<TelegramError, StickerSets>

    suspend fun changeStickerSet(
        setId: Long,
        isInstalled: Boolean,
        isArchived: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun reorderInstalledStickerSets(
        stickerType: StickerType,
        stickerSetIds: List<Long>,
    ): Either<TelegramError, Unit>

    suspend fun addRecentSticker(sticker: InputFile): Either<TelegramError, List<Sticker>>

    suspend fun removeRecentSticker(sticker: InputFile): Either<TelegramError, Unit>

    suspend fun clearRecentStickers(): Either<TelegramError, Unit>

    suspend fun addFavoriteSticker(sticker: InputFile): Either<TelegramError, Unit>

    suspend fun removeFavoriteSticker(sticker: InputFile): Either<TelegramError, Unit>

    suspend fun searchEmojis(
        text: String,
        inputLanguageCodes: List<String>,
    ): Either<TelegramError, EmojiKeywords>

    suspend fun getEmojiCategories(type: EmojiCategoryType?): Either<TelegramError, EmojiCategories>

    suspend fun addSavedAnimation(animation: InputFile): Either<TelegramError, Unit>

    suspend fun removeSavedAnimation(animation: InputFile): Either<TelegramError, Unit>

    suspend fun searchGifs(
        chatId: Long,
        query: String,
        offset: String,
    ): Either<TelegramError, InlineQueryResults>
}
