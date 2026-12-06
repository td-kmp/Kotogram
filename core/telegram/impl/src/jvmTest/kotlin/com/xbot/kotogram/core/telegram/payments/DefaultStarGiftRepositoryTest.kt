package com.xbot.kotogram.core.telegram.payments

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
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
        val gifts = account.koinScope.get<StarGiftRepository>()

        watching(gifts.receivedGifts(OWNER, ReceivedGiftsFilter())) { list ->
            list.first { it?.gifts?.size == 2 }
            gifts.loadMoreReceivedGifts(OWNER, ReceivedGiftsFilter())
            list.first { ids(it) == listOf("a", "b", "c") && it?.nextOffset == "" }
            gifts.setPinnedGifts(OWNER, ["c"])
            list.first { ids(it) == listOf("c", "a", "b") && it?.gifts?.first()?.isPinned == true }
            gifts.sellGift("a")

            assertEquals(2, list.first { ids(it) == listOf("c", "b") }?.totalCount)
        }
    }

    @Test
    fun anUnsavedGiftLeavesAListOfSavedOnes() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetReceivedGifts(ownerId = OWNER, excludeUnsaved = true, limit = 50)] =
            ReceivedGifts(totalCount = 1, gifts = [receivedGift("a")])
        val gifts = account.koinScope.get<StarGiftRepository>()

        watching(gifts.receivedGifts(OWNER, ReceivedGiftsFilter(excludeUnsaved = true))) { list ->
            list.first { it?.gifts?.size == 1 }
            gifts.toggleGiftIsSaved("a", isSaved = false)

            list.first { it?.gifts?.isEmpty() == true }
        }
    }

    private fun ids(gifts: ReceivedGifts?): List<String>? = gifts?.gifts?.map(ReceivedGift::receivedGiftId)

    private companion object {
        val OWNER = MessageSenderChat(chatId = -100)
    }
}
