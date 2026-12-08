package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.addingGiftCollection
import com.xbot.kotogram.core.telegram.store.deletingGiftCollection
import com.xbot.kotogram.core.telegram.store.reloadingReceivedGifts
import com.xbot.kotogram.core.telegram.store.reorderingGiftCollections
import com.xbot.kotogram.core.telegram.store.replacingGiftCollection
import com.xbot.kotogram.core.telegram.store.withGiftCollections
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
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
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultStarGiftCollectionRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : StarGiftCollectionRepository {
    override fun giftCollections(ownerId: MessageSender): Flow<List<GiftCollection>> = channelFlow {
        launch {
            client.request(GetGiftCollections(ownerId = ownerId)).onRight { found ->
                store.update { state ->
                    state.copy(payments = state.payments.withGiftCollections(ownerId, found.collections))
                }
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
    ).onRight { store.update { state -> state.copy(payments = state.payments.addingGiftCollection(ownerId, it)) } }

    override suspend fun reorderGiftCollections(
        ownerId: MessageSender,
        collectionIds: List<Int>,
    ): Either<TelegramError, Unit> =
        client.request(ReorderGiftCollections(ownerId = ownerId, collectionIds = collectionIds)).map {
            store.update { state ->
                state.copy(payments = state.payments.reorderingGiftCollections(ownerId, collectionIds))
            }
        }

    override suspend fun deleteGiftCollection(
        ownerId: MessageSender,
        collectionId: Int,
    ): Either<TelegramError, Unit> =
        client.request(DeleteGiftCollection(ownerId = ownerId, collectionId = collectionId)).map {
            store.update { state ->
                state.copy(payments = state.payments.deletingGiftCollection(ownerId, collectionId))
            }
        }

    override suspend fun setGiftCollectionName(
        ownerId: MessageSender,
        collectionId: Int,
        name: String,
    ): Either<TelegramError, GiftCollection> = client.request(
        SetGiftCollectionName(ownerId = ownerId, collectionId = collectionId, name = name),
    ).onRight { store.update { state -> state.copy(payments = state.payments.replacingGiftCollection(ownerId, it)) } }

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
        store.update { state -> state.copy(payments = state.payments.replacingGiftCollection(ownerId, collection)) }
        store.update { it.copy(payments = it.payments.reloadingReceivedGifts(ownerId, collection.id)) }
    }
}
