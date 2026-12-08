package com.xbot.kotogram.core.telegram.calls

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.isLoaded
import com.xbot.kotogram.core.telegram.account.items
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.store.message
import io.xbot.tdlib.api.Call
import io.xbot.tdlib.api.CallDiscardReasonHungUp
import io.xbot.tdlib.api.CallDiscardReasonMissed
import io.xbot.tdlib.api.CallStateDiscarded
import io.xbot.tdlib.api.CallStatePending
import io.xbot.tdlib.api.FoundMessages
import io.xbot.tdlib.api.MessageCall
import io.xbot.tdlib.api.SearchCallMessages
import io.xbot.tdlib.api.UpdateCall
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateNewCallSignalingData
import io.xbot.tdlib.api.UpdateNewMessage
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultCallRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-calls").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aCallIsActiveUntilTdlibDiscardsItAndItsSignalingComesThrough() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val calls = account.test.callRepository

        watching(calls.callSignalingData) { signaling ->
            tdLib.sendUpdate(client, UpdateCall(call(state = CallStatePending())))
            calls.activeCalls.first { it.singleOrNull()?.id == CALL }
            tdLib.sendUpdate(client, UpdateNewCallSignalingData(callId = CALL, data = byteArrayOf(1, 2)))
            signaling.first { it?.callId == CALL && it.data.contentEquals(byteArrayOf(1, 2)) }
            tdLib.sendUpdate(client, UpdateCall(call(state = CallStateDiscarded(reason = CallDiscardReasonHungUp))))

            calls.activeCalls.first { it.isEmpty() }
            calls.call(CALL).first { it?.state is CallStateDiscarded }
        }
    }

    @Test
    fun theHistoryTakesNewCallsAndLosesDeletedOnes() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[SearchCallMessages(limit = 50)] =
            FoundMessages(totalCount = 1, messages = [callMessage(1, outgoing = true)])
        tdLib.results[SearchCallMessages(limit = 50, onlyMissed = true)] = FoundMessages(totalCount = 0)
        val history = account.test.callListRepository

        val all = history.callMessagesContext(onlyMissed = false)
        val missed = history.callMessagesContext(onlyMissed = true)
        all.state.first { it.items.size == 1 }
        missed.state.first { it.isLoaded }
        tdLib.sendUpdate(client, UpdateNewMessage(callMessage(2, outgoing = false)))
        all.state.first { state -> state.items.map { it.id } == [2L, 1L] }
        missed.state.first { state -> state.items.map { it.id } == [2L] }
        tdLib.sendUpdate(client, UpdateDeleteMessages(chatId = CHAT, messageIds = [1], isPermanent = true))

        all.state.first { state -> state.items.map { it.id } == [2L] }
        assertEquals(1, all.totalCount.value)
        all.close()
        missed.close()
    }

    private fun call(state: io.xbot.tdlib.api.CallState) = Call(id = CALL, userId = 2, state = state)

    private fun callMessage(
        id: Long,
        outgoing: Boolean,
    ) = message(id = id, chatId = CHAT, isOutgoing = outgoing).copy(
        content = MessageCall(discardReason = if (outgoing) CallDiscardReasonHungUp else CallDiscardReasonMissed),
    )

    private companion object {
        const val CALL = 7
        const val CHAT = 2L
    }
}
