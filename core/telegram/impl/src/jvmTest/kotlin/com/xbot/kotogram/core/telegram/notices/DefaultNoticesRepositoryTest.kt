package com.xbot.kotogram.core.telegram.notices

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.account.values
import com.xbot.kotogram.core.telegram.payments.PremiumRepository
import com.xbot.kotogram.core.telegram.payments.SpeedLimitNotification
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GetApplicationConfig
import io.xbot.tdlib.api.GetPremiumState
import io.xbot.tdlib.api.JsonValueString
import io.xbot.tdlib.api.PremiumState
import io.xbot.tdlib.api.SuggestedActionCheckPassword
import io.xbot.tdlib.api.SuggestedActionEnableArchiveAndMuteNewChats
import io.xbot.tdlib.api.UpdateFreezeState
import io.xbot.tdlib.api.UpdateSpeedLimitNotification
import io.xbot.tdlib.api.UpdateSuggestedActions
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test

class DefaultNoticesRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-notices").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun suggestionsAndTheFreezeFollowTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val notices = account.test.noticesRepository

        tdLib.sendUpdate(
            client,
            UpdateSuggestedActions(
                addedActions = [SuggestedActionCheckPassword, SuggestedActionEnableArchiveAndMuteNewChats],
                removedActions = [],
            ),
        )
        notices.suggestedActions.first { it.size == 2 }
        tdLib.sendUpdate(
            client,
            UpdateSuggestedActions(addedActions = [], removedActions = [SuggestedActionCheckPassword]),
        )
        notices.suggestedActions.first { it == listOf(SuggestedActionEnableArchiveAndMuteNewChats) }
        tdLib.sendUpdate(
            client,
            UpdateFreezeState(isFrozen = true, freezingDate = 1, deletionDate = 2, appealLink = "a"),
        )

        notices.freezeState.first { it == FreezeState(true, 1, 2, "a") }
    }

    @Test
    fun theConfigAndPremiumStateAreStoreViewsAndASlowdownComesThrough() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[GetApplicationConfig] = JsonValueString(value = "config")
        tdLib.results[GetPremiumState] = PremiumState(state = FormattedText("Premium"))
        val premium = account.test.premiumRepository

        account.test.noticesRepository.applicationConfig().values().first {
            (it as? JsonValueString)?.value ==
                "config"
        }
        premium.premiumState().values().first { it?.state?.text == "Premium" }
        watching(premium.speedLimitNotification) { slowdown ->
            premium.premiumState().values().first { it != null }
            tdLib.sendUpdate(client, UpdateSpeedLimitNotification(isUpload = true))
            slowdown.first { it == SpeedLimitNotification(isUpload = true) }
            premium.acknowledgeSpeedLimitNotification()
            slowdown.first { it == null }
        }
    }
}
