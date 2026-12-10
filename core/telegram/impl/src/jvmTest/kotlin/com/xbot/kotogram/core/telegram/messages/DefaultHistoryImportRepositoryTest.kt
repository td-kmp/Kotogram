package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.GetMessageFileType
import io.xbot.tdlib.api.GetMessageImportConfirmationText
import io.xbot.tdlib.api.MessageFileTypePrivate
import io.xbot.tdlib.api.Text
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultHistoryImportRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-history-import").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun anImportIsCheckedByTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetMessageFileType(messageFileHead = HEAD)] = MessageFileTypePrivate(name = "Alice")
        tdLib.results[GetMessageImportConfirmationText(chatId = 5)] = Text(text = "Import into Alice?")
        val importer = account.test.historyImportRepository

        assertEquals("Alice", (importer.getMessageFileType(HEAD).getOrNull() as? MessageFileTypePrivate)?.name)
        assertEquals("Import into Alice?", importer.getMessageImportConfirmationText(5).getOrNull())
    }

    private companion object {
        const val HEAD = "[12/7/20, 9:00:00 AM] Alice: hi"
    }
}
