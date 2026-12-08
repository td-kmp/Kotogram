package com.xbot.kotogram.core.telegram.localization

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.TelegramTestRuntime
import com.xbot.kotogram.core.telegram.account.TestAccountGraph
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.LanguagePackInfo
import io.xbot.tdlib.api.LanguagePackString
import io.xbot.tdlib.api.LanguagePackStringValueOrdinary
import io.xbot.tdlib.api.OptionValueString
import io.xbot.tdlib.api.UpdateOption
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SuggestedLocalizationRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-suggested-localization").toString()
    private val continueInRussian = LanguagePackStringValueOrdinary("Продолжить на русском")
    private val tdLib = FakeTdLib().apply {
        languagePacks["ru"] = FakeTdLib.Pack(
            LanguagePackInfo(id = "ru", pluralCode = "ru"),
            [LanguagePackString(CONTINUE_ON_LANGUAGE, continueInRussian)],
        )
        languagePacks["en"] = FakeTdLib.Pack(LanguagePackInfo(id = "en", pluralCode = "en"), [])
    }

    @Test
    fun theSignInOffersTheServersLanguage() = runTelegram(tdLib, root) {
        val auth = awaitAuth()
        tdLib.sendUpdate(clientOf(auth.id), suggest("ru"))

        val info = auth.test.offered().filterNotNull().first()

        assertEquals("ru", info.languagePackId)
        assertEquals(mapOf(CONTINUE_ON_LANGUAGE to continueInRussian), info.extractedEntries)
        assertEquals(["ru", "en"], info.availableLocalizations.map { it.id })
    }

    @Test
    fun theSignInDoesntOfferTheLanguageInUse() = runTelegram(tdLib, root) {
        val auth = awaitAuth()
        assertEquals(Unit, graph.localizationRepository.downloadAndApplyLocalization("ru").getOrNull())
        receiveSuggestion(auth.test, clientOf(auth.id), "ru")

        assertNull(auth.test.offered().first())
    }

    @Test
    fun theSignInOffersALanguageSeenBefore() = runTelegram(tdLib, root) {
        val auth = awaitAuth()
        auth.test.suggestedLocalizationRepository.markSuggestedLocalizationAsSeen("ru")
        tdLib.sendUpdate(clientOf(auth.id), suggest("ru"))

        assertEquals("ru", auth.test.offered().filterNotNull().first().languagePackId)
    }

    @Test
    fun anAccountIsOfferedTheServersLanguageUntilItIsSeen() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.sendUpdate(clientOf(account.id), suggest("ru"))
        assertEquals("ru", account.test.offered().filterNotNull().first().languagePackId)

        account.test.suggestedLocalizationRepository.markSuggestedLocalizationAsSeen("ru")

        assertNull(account.test.offered().first())
    }

    @Test
    fun anAccountIsNeverOfferedEnglish() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        receiveSuggestion(account.test, clientOf(account.id), "en")

        assertNull(account.test.offered().first())
    }

    private suspend fun TelegramTestRuntime.receiveSuggestion(
        graph: TestAccountGraph,
        client: Int,
        languagePackId: String,
    ) {
        tdLib.sendUpdate(client, suggest(languagePackId))
        awaitCondition { graph.accountStore.state.value.options.suggestedLanguagePackId == languagePackId }
    }

    private fun TestAccountGraph.offered() =
        suggestedLocalizationRepository.currentlySuggestedLocalization(extractKeys = [CONTINUE_ON_LANGUAGE])

    private fun suggest(languagePackId: String) =
        UpdateOption(name = "suggested_language_pack_id", value = OptionValueString(languagePackId))
}

private const val CONTINUE_ON_LANGUAGE = "Login.ContinueOnLanguage"
