package com.xbot.kotogram.core.telegram.resolve

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.GetSupportName
import io.xbot.tdlib.api.Text
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultResolveRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-resolve").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aRequestIsTdlibsAnswer() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetSupportName] = Text(text = "Telegram Support")

        assertEquals("Telegram Support", account.test.resolveRepository.getSupportName().getOrNull()?.text)
    }
}
