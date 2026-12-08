package com.xbot.kotogram.core.telegram.payments

import com.jamal_aliev.paginator.core.page.PaginatorUiState
import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.isLoaded
import com.xbot.kotogram.core.telegram.account.items
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.GetReceivedGifts
import io.xbot.tdlib.api.MessageSenderChat
import io.xbot.tdlib.api.ReceivedGift
import io.xbot.tdlib.api.ReceivedGifts
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultStarGiftRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-star-gifts").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun receivedGiftsPageAndTakeThisAccountsChanges() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetReceivedGifts(ownerId = OWNER, limit = 50)] =
            ReceivedGifts(totalCount = 3, gifts = [receivedGift("a"), receivedGift("b")], nextOffset = "2")
        tdLib.results[GetReceivedGifts(ownerId = OWNER, offset = "2", limit = 50)] =
            ReceivedGifts(totalCount = 3, gifts = [receivedGift("c")])
        val gifts = account.test.starGiftRepository

        val list = gifts.receivedGiftsContext(OWNER, ReceivedGiftsFilter())
        list.state.first { it.items.size == 2 }
        list.loadMore()
        list.state.first { ids(it) == ["a", "b", "c"] }
        gifts.setPinnedGifts(OWNER, ["c"])
        list.state.first { ids(it) == ["c", "a", "b"] && it.items.first().isPinned }
        gifts.sellGift("a")

        list.state.first { ids(it) == ["c", "b"] }
        assertEquals(2, list.totalCount.value)
        list.close()
    }

    @Test
    fun anUnsavedGiftLeavesAListOfSavedOnes() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetReceivedGifts(ownerId = OWNER, excludeUnsaved = true, limit = 50)] =
            ReceivedGifts(totalCount = 1, gifts = [receivedGift("a")])
        val gifts = account.test.starGiftRepository

        val list = gifts.receivedGiftsContext(OWNER, ReceivedGiftsFilter(excludeUnsaved = true))
        list.state.first { it.items.size == 1 }
        tdLib.results[GetReceivedGifts(ownerId = OWNER, excludeUnsaved = true, limit = 50)] = ReceivedGifts()
        gifts.toggleGiftIsSaved("a", isSaved = false)

        list.state.first { it.isLoaded && it.items.isEmpty() }
        list.close()
    }

    private fun ids(state: PaginatorUiState<ReceivedGift>): List<String> = state.items.map(ReceivedGift::receivedGiftId)

    private companion object {
        val OWNER = MessageSenderChat(chatId = -100)
    }
}
