package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.store.message
import io.xbot.tdlib.api.EditMessageLiveLocation
import io.xbot.tdlib.api.SetPollAnswer
import io.xbot.tdlib.api.UpdateActiveLiveLocationMessages
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertTrue

class DefaultLiveLocationRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-live-locations").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theActiveLiveLocationsFollowTdlibAndOneStops() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val repository = account.test.liveLocationRepository

        tdLib.sendUpdate(client, UpdateActiveLiveLocationMessages(messages = [message(10)]))
        repository.activeLiveLocationMessages.first { active -> active.map { it.id } == listOf(10L) }
        repository.editMessageLiveLocation(chatId = 0, messageId = 10, location = null)

        assertTrue(EditMessageLiveLocation(chatId = 0, messageId = 10, location = null) in tdLib.requestsOf(client))
    }

    @Test
    fun aPollsAnswerGoesToTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)

        account.test.pollRepository.setPollAnswer(chatId = 5, messageId = 6, optionIds = [1])

        assertTrue(SetPollAnswer(chatId = 5, messageId = 6, optionIds = [1]) in tdLib.requestsOf(clientOf(account.id)))
    }
}
