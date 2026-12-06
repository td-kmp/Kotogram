package com.xbot.kotogram.core.telegram.localization

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import io.xbot.tdlib.api.LanguagePackInfo
import io.xbot.tdlib.api.LanguagePackString
import io.xbot.tdlib.api.LanguagePackStringValueOrdinary
import io.xbot.tdlib.api.OptionValue
import io.xbot.tdlib.api.OptionValueEmpty
import io.xbot.tdlib.api.OptionValueString
import io.xbot.tdlib.api.SetOption
import io.xbot.tdlib.api.UpdateLanguagePackStrings
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class LocalizationOptionsTest {
    private val root = Files.createTempDirectory("kotogram-localization-options").toString()
    private val tdLib = FakeTdLib().apply {
        languagePacks["ru"] = FakeTdLib.Pack(
            LanguagePackInfo(id = "ru", pluralCode = "ru"),
            [LanguagePackString("A", LanguagePackStringValueOrdinary("а"))],
        )
    }

    @Test
    fun everyInstanceTakesTheAppsPack() = runTelegram(tdLib, root) {
        val client = clientOf(awaitAuth().id)
        assertEquals(OptionValueString("macos"), option(client, "localization_target"))
        assertEquals(OptionValueString("$root/langpack"), option(client, "language_pack_database_path"))
        assertEquals(OptionValueEmpty, option(client, "language_pack_id"))

        koin.get<LocalizationRepository>().downloadAndApplyLocalization("ru")

        awaitCondition { option(client, "language_pack_id") == OptionValueString("ru") }
    }

    @Test
    fun anUpdateFromAnyInstanceChangesTheStrings() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val localizations = koin.get<LocalizationRepository>()
        localizations.downloadAndApplyLocalization("ru")

        tdLib.sendUpdate(
            clientOf(account.id),
            UpdateLanguagePackStrings(
                localizationTarget = "macos",
                languagePackId = "ru",
                strings = [LanguagePackString("A", LanguagePackStringValueOrdinary("новое а"))],
            ),
        )

        localizations.state.first {
            (it as? LanguageState.Loaded)?.pack?.string("A") == LanguagePackStringValueOrdinary("новое а")
        }
    }

    private fun option(
        client: Int,
        name: String,
    ): OptionValue? = tdLib.requestsOf(client).filterIsInstance<SetOption>().lastOrNull { it.name == name }?.value
}
