package com.xbot.kotogram.core.telegram.payments

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.items
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.AffiliateProgramInfo
import io.xbot.tdlib.api.AffiliateProgramParameters
import io.xbot.tdlib.api.AffiliateProgramSortOrderProfitability
import io.xbot.tdlib.api.AffiliateTypeCurrentUser
import io.xbot.tdlib.api.ConnectAffiliateProgram
import io.xbot.tdlib.api.ConnectedAffiliateProgram
import io.xbot.tdlib.api.ConnectedAffiliatePrograms
import io.xbot.tdlib.api.DisconnectAffiliateProgram
import io.xbot.tdlib.api.FoundAffiliateProgram
import io.xbot.tdlib.api.FoundAffiliatePrograms
import io.xbot.tdlib.api.GetConnectedAffiliatePrograms
import io.xbot.tdlib.api.SearchAffiliatePrograms
import io.xbot.tdlib.api.StarAmount
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultAffiliateProgramRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-affiliates").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun connectedProgramsTakeThisAccountsConnections() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetConnectedAffiliatePrograms(affiliate = AffiliateTypeCurrentUser, limit = 50)] =
            ConnectedAffiliatePrograms(totalCount = 1, programs = [connected("a", bot = 5)])
        tdLib.results[ConnectAffiliateProgram(affiliate = AffiliateTypeCurrentUser, botUserId = 6)] =
            connected("b", bot = 6)
        tdLib.results[DisconnectAffiliateProgram(affiliate = AffiliateTypeCurrentUser, url = "a")] =
            connected("a", bot = 5)
        val affiliates = account.test.affiliateProgramRepository

        val programs = affiliates.connectedAffiliateProgramsContext(AffiliateTypeCurrentUser)
        programs.state.first { it.items.size == 1 }
        affiliates.connectAffiliateProgram(AffiliateTypeCurrentUser, 6)
        programs.state.first { state -> state.items.map { it.url } == ["b", "a"] }
        assertEquals(2, programs.totalCount.value)
        affiliates.disconnectAffiliateProgram(AffiliateTypeCurrentUser, "a")

        programs.state.first { state -> state.items.map { it.url } == ["b"] }
        assertEquals(1, programs.totalCount.value)
        programs.close()
    }

    @Test
    fun foundProgramsLoadPageByPage() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val first =
            SearchAffiliatePrograms(AffiliateTypeCurrentUser, AffiliateProgramSortOrderProfitability, limit = 50)
        tdLib.results[first] = FoundAffiliatePrograms(totalCount = 3, programs = [found(5), found(6)], nextOffset = "2")
        tdLib.results[first.copy(offset = "2")] =
            FoundAffiliatePrograms(totalCount = 3, programs = [found(6), found(7)])
        val affiliates = account.test.affiliateProgramRepository

        val found = affiliates.foundAffiliateProgramsContext(
            AffiliateTypeCurrentUser,
            AffiliateProgramSortOrderProfitability,
        )
        found.state.first { it.items.size == 2 }
        found.loadMore()

        found.state.first { state -> state.items.map { it.botUserId } == [5L, 6L, 7L] }
        found.close()
    }

    private fun connected(
        url: String,
        bot: Long,
    ) = ConnectedAffiliateProgram(url = url, botUserId = bot, parameters = AffiliateProgramParameters())

    private fun found(bot: Long) = FoundAffiliateProgram(
        botUserId = bot,
        info = AffiliateProgramInfo(
            parameters = AffiliateProgramParameters(),
            dailyRevenuePerUserAmount = StarAmount(),
        ),
    )
}
