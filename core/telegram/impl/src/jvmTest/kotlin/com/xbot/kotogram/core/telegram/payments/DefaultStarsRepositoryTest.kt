package com.xbot.kotogram.core.telegram.payments

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.items
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.EditStarSubscription
import io.xbot.tdlib.api.GetStarSubscriptions
import io.xbot.tdlib.api.GetStarTransactions
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.StarAmount
import io.xbot.tdlib.api.StarSubscription
import io.xbot.tdlib.api.StarSubscriptionPricing
import io.xbot.tdlib.api.StarSubscriptionTypeChannel
import io.xbot.tdlib.api.StarSubscriptions
import io.xbot.tdlib.api.StarTransaction
import io.xbot.tdlib.api.StarTransactionTypePremiumBotDeposit
import io.xbot.tdlib.api.StarTransactions
import io.xbot.tdlib.api.UpdateOwnedStarCount
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DefaultStarsRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-stars").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theBalanceIsReloadedAsTdlibDoesAndFollowsItsUpdates() = runTelegram(tdLib, root) {
        val account = signIn(userId = ME)
        val client = clientOf(account.id)
        tdLib.results[GetStarTransactions(ownerId = MessageSenderUser(ME), limit = 1)] =
            StarTransactions(starAmount = StarAmount())
        val stars = account.test.starsRepository

        watching(stars.ownedStarCount()) { balance ->
            awaitCondition {
                GetStarTransactions(ownerId = MessageSenderUser(ME), limit = 1) in tdLib.requestsOf(client)
            }
            tdLib.sendUpdate(client, UpdateOwnedStarCount(StarAmount(starCount = 50)))

            balance.first { it?.starCount == 50L }
        }
    }

    @Test
    fun myTransactionsReloadWhenTheBalanceChanges() = runTelegram(tdLib, root) {
        val account = signIn(userId = ME)
        val client = clientOf(account.id)
        val firstPage = GetStarTransactions(ownerId = MessageSenderUser(ME), limit = 50)
        tdLib.results[firstPage] =
            StarTransactions(starAmount = StarAmount(), transactions = [transaction("a")], nextOffset = "1")
        tdLib.results[GetStarTransactions(ownerId = MessageSenderUser(ME), offset = "1", limit = 50)] =
            StarTransactions(starAmount = StarAmount(), transactions = [transaction("z")])
        val stars = account.test.starsRepository

        val list = stars.starTransactionsContext(MessageSenderUser(ME), subscriptionId = "", direction = null)
        list.state.first { it.items.size == 1 }
        list.loadMore()
        list.state.first { it.items.size == 2 }
        tdLib.results[firstPage] = StarTransactions(
            starAmount = StarAmount(starCount = 10),
            transactions = [transaction("b"), transaction("a")],
            nextOffset = "2",
        )
        tdLib.sendUpdate(client, UpdateOwnedStarCount(StarAmount(starCount = 10)))

        list.state.first { state -> state.items.map { it.id } == ["b", "a", "z"] }
        assertEquals(10L, list.firstPage.value?.starAmount?.starCount)
        list.close()
    }

    @Test
    fun aCanceledSubscriptionShowsCanceled() = runTelegram(tdLib, root) {
        val account = signIn(userId = ME)
        tdLib.results[GetStarSubscriptions()] = StarSubscriptions(
            starAmount = StarAmount(),
            subscriptions = [
                StarSubscription(
                    id = "s",
                    pricing = StarSubscriptionPricing(),
                    type = StarSubscriptionTypeChannel(),
                ),
            ],
        )
        val stars = account.test.starsRepository

        val list = stars.starSubscriptionsContext(onlyExpiring = false)
        list.state.first { it.items.size == 1 }
        stars.editStarSubscription("s", isCanceled = true)

        list.state.first { it.items.single().isCanceled }
        list.close()
        assertTrue(EditStarSubscription("s", isCanceled = true) in tdLib.requestsOf(clientOf(account.id)))
    }

    private fun transaction(id: String) =
        StarTransaction(id = id, starAmount = StarAmount(starCount = 1), type = StarTransactionTypePremiumBotDeposit)

    private companion object {
        const val ME = 1L
    }
}
