package com.xbot.kotogram.core.telegram.payments

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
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
        val affiliates = account.koinScope.get<AffiliateProgramRepository>()

        watching(affiliates.connectedAffiliatePrograms(AffiliateTypeCurrentUser)) { programs ->
            programs.first { it?.programs?.size == 1 }
            affiliates.connectAffiliateProgram(AffiliateTypeCurrentUser, 6)
            programs.first { list -> list?.programs?.map { it.url } == listOf("b", "a") && list.totalCount == 2 }
            affiliates.disconnectAffiliateProgram(AffiliateTypeCurrentUser, "a")

            programs.first { list -> list?.programs?.map { it.url } == listOf("b") && list.totalCount == 1 }
        }
    }

    @Test
    fun foundProgramsLoadPageByPage() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val first =
            SearchAffiliatePrograms(AffiliateTypeCurrentUser, AffiliateProgramSortOrderProfitability, limit = 50)
        tdLib.results[first] = FoundAffiliatePrograms(totalCount = 3, programs = [found(5), found(6)], nextOffset = "2")
        tdLib.results[first.copy(offset = "2")] =
            FoundAffiliatePrograms(totalCount = 3, programs = [found(6), found(7)])
        val affiliates = account.koinScope.get<AffiliateProgramRepository>()

        watching(
            affiliates.foundAffiliatePrograms(AffiliateTypeCurrentUser, AffiliateProgramSortOrderProfitability),
        ) { found ->
            found.first { it?.programs?.size == 2 }
            val hasMore = affiliates.loadMoreFoundAffiliatePrograms(
                AffiliateTypeCurrentUser,
                AffiliateProgramSortOrderProfitability,
            )
            assertEquals(false, hasMore.getOrNull())

            found.first { list -> list?.programs?.map { it.botUserId } == listOf(5L, 6L, 7L) }
        }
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
