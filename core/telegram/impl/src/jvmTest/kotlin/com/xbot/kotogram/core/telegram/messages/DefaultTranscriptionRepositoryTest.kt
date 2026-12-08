package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.UpdateSpeechRecognitionTrial
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test

class DefaultTranscriptionRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-transcription").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theTrialFollowsTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val transcription = account.test.transcriptionRepository

        tdLib.sendUpdate(
            clientOf(account.id),
            UpdateSpeechRecognitionTrial(maxMediaDuration = 30, weeklyCount = 2, leftCount = 1, nextResetDate = 100),
        )

        transcription.speechRecognitionTrial.first { it == SpeechRecognitionTrial(30, 2, 1, 100) }
    }
}
