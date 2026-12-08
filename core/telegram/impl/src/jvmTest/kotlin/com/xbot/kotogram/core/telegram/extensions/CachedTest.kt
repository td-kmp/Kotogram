package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.GetReadDatePrivacySettings
import io.xbot.tdlib.api.ReadDatePrivacySettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.transformWhile
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class CachedTest {
    private val root = Files.createTempDirectory("kotogram-cached").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aFailedAskReachesTheScreen() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)

        val chat = account.test.peerRepository.chat(UNKNOWN).first { it !is Loadable.Loading }

        assertIs<Loadable.Failed<*>>(chat)
    }

    @Test
    fun aValueAskedAgainKeepsWhatWasThereUntilTheAnswer() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val privacy = account.test.privacyRepository
        tdLib.results[GetReadDatePrivacySettings] = ReadDatePrivacySettings(showReadDate = true)
        privacy.readDatePrivacySettings().first { it.value?.showReadDate == true }
        tdLib.results[GetReadDatePrivacySettings] = ReadDatePrivacySettings(showReadDate = false)

        val seen = privacy.readDatePrivacySettings()
            .transformWhile {
                emit(it)
                it.value?.showReadDate != false
            }
            .toList()

        assertTrue(seen.none { it is Loadable.Loading })
        assertEquals(false, seen.last().value?.showReadDate)
    }

    private companion object {
        const val UNKNOWN = 42L
    }
}
