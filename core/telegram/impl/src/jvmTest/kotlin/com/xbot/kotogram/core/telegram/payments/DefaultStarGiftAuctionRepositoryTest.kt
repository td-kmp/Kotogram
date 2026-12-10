package com.xbot.kotogram.core.telegram.payments

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.AuctionStateActive
import io.xbot.tdlib.api.AuctionStateFinished
import io.xbot.tdlib.api.CloseGiftAuction
import io.xbot.tdlib.api.GetGiftAuctionState
import io.xbot.tdlib.api.GiftAuctionState
import io.xbot.tdlib.api.OpenGiftAuction
import io.xbot.tdlib.api.UpdateGiftAuctionState
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test

class DefaultStarGiftAuctionRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-gift-auctions").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aViewedAuctionIsOpenAndFollowsTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[GetGiftAuctionState(auctionId = "auction")] =
            GiftAuctionState(gift = gift(7), state = AuctionStateActive())
        val auctions = account.test.starGiftAuctionRepository

        watching(auctions.giftAuctionState("auction")) { state ->
            state.first { it?.gift?.id == 7L }
            awaitCondition { OpenGiftAuction(giftId = 7) in tdLib.requestsOf(client) }
            tdLib.sendUpdate(
                client,
                UpdateGiftAuctionState(GiftAuctionState(gift = gift(7), state = AuctionStateFinished())),
            )

            state.first { it?.state is AuctionStateFinished }
        }
        awaitCondition { CloseGiftAuction(giftId = 7) in tdLib.requestsOf(client) }
    }
}
