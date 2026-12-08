package com.xbot.kotogram.core.telegram.secureid

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.GetPreferredCountryLanguage
import io.xbot.tdlib.api.Text
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultSecureIdRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-secure-id").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aRequestIsTdlibsAnswer() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetPreferredCountryLanguage(countryCode = "DE")] = Text(text = "de")

        assertEquals("de", account.test.secureIdRepository.getPreferredCountryLanguage("DE").getOrNull())
    }
}
