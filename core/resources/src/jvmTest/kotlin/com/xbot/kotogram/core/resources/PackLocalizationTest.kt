package com.xbot.kotogram.core.resources

import com.xbot.kotogram.core.resources.extensions.toLocalization
import com.xbot.kotogram.core.telegram.localization.LanguagePack
import com.xbot.kotogram.core.telegram.localization.LanguageState
import io.xbot.tdlib.api.LanguagePackInfo
import io.xbot.tdlib.api.LanguagePackStringValueOrdinary
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PackLocalizationTest {
    private val pack = LanguagePack(
        info = LanguagePackInfo(id = "x-ru", baseLanguagePackId = "ru", isRtl = false),
        strings = mapOf("A" to LanguagePackStringValueOrdinary("своё")),
        baseStrings = mapOf(
            "A" to LanguagePackStringValueOrdinary("базовое"),
            "B" to LanguagePackStringValueOrdinary("из базы"),
        ),
    )

    @Test
    fun aLoadedPackReadsItsOwnStringsThenItsBase() {
        val localization = LanguageState.Loaded(pack).toLocalization()
        assertEquals(pack.info, localization?.language)
        assertEquals(LanguagePackStringValueOrdinary("своё"), localization?.string("A"))
        assertEquals(LanguagePackStringValueOrdinary("из базы"), localization?.string("B"))
        assertNull(localization?.string("C"))
    }

    @Test
    fun englishIsTheBundleAndLoadingIsNothingYet() {
        assertEquals(BundledLocalization, LanguageState.Bundled.toLocalization())
        assertNull(LanguageState.Loading.toLocalization())
    }

    @Test
    fun theSamePackIsTheSameLocalization() =
        assertEquals(LanguageState.Loaded(pack).toLocalization(), LanguageState.Loaded(pack.copy()).toLocalization())
}
