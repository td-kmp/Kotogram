package com.xbot.kotogram.core.telegram.payments

import com.xbot.kotogram.core.telegram.extensions.appending
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.PageLoader
import io.xbot.tdlib.api.GetReceivedGifts
import io.xbot.tdlib.api.ReceivedGifts
import io.xbot.tdlib.client.TdClient

// Adapted from TelegramCore's ProfileGiftsContext, which ProfileGiftsCollectionsContext also keeps per collection.
internal class ReceivedGiftLists(
    store: AccountStore,
    client: TdClient,
) {
    val pages = PageLoader(
        store = store,
        pages = { it.payments.receivedGifts },
        withPages = { state, pages -> state.copy(payments = state.payments.copy(receivedGifts = pages)) },
        nextOffset = ReceivedGifts::nextOffset,
        appending = ReceivedGifts::appending,
    ) { key, offset ->
        val filter = key.filter
        val request = GetReceivedGifts(
            ownerId = key.ownerId,
            collectionId = filter.collectionId,
            excludeUnsaved = filter.excludeUnsaved,
            excludeSaved = filter.excludeSaved,
            excludeUnlimited = filter.excludeUnlimited,
            excludeUpgradable = filter.excludeUpgradable,
            excludeNonUpgradable = filter.excludeNonUpgradable,
            excludeUpgraded = filter.excludeUpgraded,
            excludeWithoutColors = filter.excludeWithoutColors,
            excludeHosted = filter.excludeHosted,
            sortByPrice = filter.sortByPrice,
            offset = offset,
            limit = PAGE,
        )
        client.request(request)
    }

    private companion object {
        const val PAGE = 50
    }
}
