package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.GiftCollection
import io.xbot.tdlib.api.MessageSender
import kotlinx.coroutines.flow.Flow

interface StarGiftCollectionRepository {
    fun giftCollections(ownerId: MessageSender): Flow<List<GiftCollection>>

    suspend fun createGiftCollection(
        ownerId: MessageSender,
        name: String,
        receivedGiftIds: List<String>,
    ): Either<TelegramError, GiftCollection>

    suspend fun reorderGiftCollections(
        ownerId: MessageSender,
        collectionIds: List<Int>,
    ): Either<TelegramError, Unit>

    suspend fun deleteGiftCollection(
        ownerId: MessageSender,
        collectionId: Int,
    ): Either<TelegramError, Unit>

    suspend fun setGiftCollectionName(
        ownerId: MessageSender,
        collectionId: Int,
        name: String,
    ): Either<TelegramError, GiftCollection>

    suspend fun addGiftCollectionGifts(
        ownerId: MessageSender,
        collectionId: Int,
        receivedGiftIds: List<String>,
    ): Either<TelegramError, GiftCollection>

    suspend fun removeGiftCollectionGifts(
        ownerId: MessageSender,
        collectionId: Int,
        receivedGiftIds: List<String>,
    ): Either<TelegramError, GiftCollection>

    suspend fun reorderGiftCollectionGifts(
        ownerId: MessageSender,
        collectionId: Int,
        receivedGiftIds: List<String>,
    ): Either<TelegramError, GiftCollection>
}
