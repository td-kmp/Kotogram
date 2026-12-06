package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.AddGiftCollectionGifts
import io.xbot.tdlib.api.CreateGiftCollection
import io.xbot.tdlib.api.DeleteGiftCollection
import io.xbot.tdlib.api.GetGiftCollections
import io.xbot.tdlib.api.GiftCollection
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.RemoveGiftCollectionGifts
import io.xbot.tdlib.api.ReorderGiftCollectionGifts
import io.xbot.tdlib.api.ReorderGiftCollections
import io.xbot.tdlib.api.SetGiftCollectionName
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Adapted from TelegramCore's ProfileGiftsCollectionsContext, whose changes update the collection's gifts.
internal class DefaultStarGiftCollectionRepository(
    private val store: AccountStore,
    private val client: TdClient,
    private val lists: ReceivedGiftLists,
) : StarGiftCollectionRepository {
    override fun giftCollections(ownerId: MessageSender): Flow<List<GiftCollection>> = channelFlow {
        launch {
            client.request(GetGiftCollections(ownerId = ownerId)).onRight { found ->
                editCollections(ownerId) { found.collections }
            }
        }
        store.state.map { it.payments.giftCollections[ownerId].orEmpty() }.distinctUntilChanged().collect { send(it) }
    }

    override suspend fun createGiftCollection(
        ownerId: MessageSender,
        name: String,
        receivedGiftIds: List<String>,
    ): Either<TelegramError, GiftCollection> = client.request(
        CreateGiftCollection(ownerId = ownerId, name = name, receivedGiftIds = receivedGiftIds),
    ).onRight { collection -> editCollections(ownerId) { it + collection } }

    override suspend fun reorderGiftCollections(
        ownerId: MessageSender,
        collectionIds: List<Int>,
    ): Either<TelegramError, Unit> =
        client.request(ReorderGiftCollections(ownerId = ownerId, collectionIds = collectionIds)).map {
            editCollections(ownerId) { collections ->
                val ordered = collectionIds.mapNotNull { id -> collections.firstOrNull { it.id == id } }
                ordered + collections.filter { it.id !in collectionIds }
            }
        }

    override suspend fun deleteGiftCollection(
        ownerId: MessageSender,
        collectionId: Int,
    ): Either<TelegramError, Unit> =
        client.request(DeleteGiftCollection(ownerId = ownerId, collectionId = collectionId)).map {
            editCollections(ownerId) { collections -> collections.filter { it.id != collectionId } }
        }

    override suspend fun setGiftCollectionName(
        ownerId: MessageSender,
        collectionId: Int,
        name: String,
    ): Either<TelegramError, GiftCollection> = client.request(
        SetGiftCollectionName(ownerId = ownerId, collectionId = collectionId, name = name),
    ).onRight { replacing(ownerId, it) }

    override suspend fun addGiftCollectionGifts(
        ownerId: MessageSender,
        collectionId: Int,
        receivedGiftIds: List<String>,
    ): Either<TelegramError, GiftCollection> = client.request(
        AddGiftCollectionGifts(ownerId = ownerId, collectionId = collectionId, receivedGiftIds = receivedGiftIds),
    ).onRight { changed(ownerId, it) }

    override suspend fun removeGiftCollectionGifts(
        ownerId: MessageSender,
        collectionId: Int,
        receivedGiftIds: List<String>,
    ): Either<TelegramError, GiftCollection> = client.request(
        RemoveGiftCollectionGifts(ownerId = ownerId, collectionId = collectionId, receivedGiftIds = receivedGiftIds),
    ).onRight { changed(ownerId, it) }

    override suspend fun reorderGiftCollectionGifts(
        ownerId: MessageSender,
        collectionId: Int,
        receivedGiftIds: List<String>,
    ): Either<TelegramError, GiftCollection> = client.request(
        ReorderGiftCollectionGifts(ownerId = ownerId, collectionId = collectionId, receivedGiftIds = receivedGiftIds),
    ).onRight { changed(ownerId, it) }

    private suspend fun changed(
        ownerId: MessageSender,
        collection: GiftCollection,
    ) {
        replacing(ownerId, collection)
        lists.pages.refresh { it.ownerId == ownerId && it.filter.collectionId == collection.id }
    }

    private fun replacing(
        ownerId: MessageSender,
        collection: GiftCollection,
    ) = editCollections(ownerId) { collections -> collections.map { if (it.id == collection.id) collection else it } }

    private fun editCollections(
        ownerId: MessageSender,
        transform: (List<GiftCollection>) -> List<GiftCollection>,
    ) = store.update { state ->
        val collections = state.payments.giftCollections
        val edited = collections.putting(ownerId, transform(collections[ownerId].orEmpty()))
        state.copy(payments = state.payments.copy(giftCollections = edited))
    }
}
