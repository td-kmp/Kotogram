package com.xbot.kotogram.core.telegram.localization

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.CountryInfo
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultCountryRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-countries").toString()
    private val uzbekistan = CountryInfo(
        countryCode = "UZ",
        name = "Uzbekistan",
        englishName = "Uzbekistan",
        flagEmoji = "",
        isHidden = false,
        callingCodes = ["998"],
    )
    private val tdLib = FakeTdLib().apply { countries = [uzbekistan] }

    @Test
    fun theSignInListsTdlibsCountries() = runTelegram(tdLib, root) {
        val countries = awaitAuth().test.countryRepository.getCountriesList()

        assertEquals([uzbekistan], countries.getOrNull())
    }

    @Test
    fun anAccountShowsATestNumberAsOne() = runTelegram(tdLib, root) {
        val info = signIn(userId = 1).test.countryRepository.getPhoneNumberInfo("9996621234")

        assertEquals("Test", info.getOrNull()?.country?.name)
    }
}
