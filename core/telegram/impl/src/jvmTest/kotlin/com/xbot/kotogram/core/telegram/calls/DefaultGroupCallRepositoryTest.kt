package com.xbot.kotogram.core.telegram.calls

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.account.values
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GetGroupCall
import io.xbot.tdlib.api.GetLiveStoryTopDonors
import io.xbot.tdlib.api.GroupCall
import io.xbot.tdlib.api.GroupCallMessage
import io.xbot.tdlib.api.GroupCallParticipant
import io.xbot.tdlib.api.LiveStoryDonors
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.UpdateGroupCall
import io.xbot.tdlib.api.UpdateGroupCallMessagesDeleted
import io.xbot.tdlib.api.UpdateGroupCallParticipant
import io.xbot.tdlib.api.UpdateGroupCallVerificationState
import io.xbot.tdlib.api.UpdateLiveStoryTopDonors
import io.xbot.tdlib.api.UpdateNewGroupCallMessage
import io.xbot.tdlib.api.UpdateNewGroupCallPaidReaction
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test

class DefaultGroupCallRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-group-calls").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aGroupCallIsAskedOnceThenFollowsTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[GetGroupCall(groupCallId = CALL)] = GroupCall(id = CALL, title = "Standup")
        val calls = account.test.groupCallRepository

        watching(calls.groupCall(CALL).values()) { call ->
            call.first { it?.title == "Standup" }
            tdLib.sendUpdate(client, UpdateGroupCall(GroupCall(id = CALL, title = "Retro")))
            call.first { it?.title == "Retro" }
        }
    }

    @Test
    fun participantsAreInTdlibsOrderAndAnEmptyOrderTakesOneOut() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val calls = account.test.groupCallRepository

        watching(calls.groupCallParticipants(CALL)) { participants ->
            tdLib.sendUpdate(client, UpdateGroupCallParticipant(CALL, participant(2, order = "5")))
            tdLib.sendUpdate(client, UpdateGroupCallParticipant(CALL, participant(3, order = "9")))
            participants.first { ids(it) == listOf(3L, 2L) }
            tdLib.sendUpdate(client, UpdateGroupCallParticipant(CALL, participant(3, order = "")))

            participants.first { ids(it) == listOf(2L) }
        }
    }

    @Test
    fun messagesDonorsVerificationAndReactionsFollowTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[GetLiveStoryTopDonors(groupCallId = CALL)] = LiveStoryDonors(totalStarCount = 10)
        val calls = account.test.groupCallRepository

        watching(calls.groupCallPaidReactions) { reactions ->
            watching(calls.groupCallMessages(CALL)) { messages ->
                tdLib.sendUpdate(client, UpdateNewGroupCallMessage(CALL, message(1)))
                tdLib.sendUpdate(client, UpdateNewGroupCallMessage(CALL, message(2)))
                messages.first { list -> list?.map { it.messageId } == listOf(1, 2) }
                tdLib.sendUpdate(client, UpdateGroupCallMessagesDeleted(CALL, messageIds = [1]))
                messages.first { list -> list?.map { it.messageId } == listOf(2) }
            }
            calls.liveStoryTopDonors(CALL).values().first { it?.totalStarCount == 10L }
            tdLib.sendUpdate(client, UpdateLiveStoryTopDonors(CALL, LiveStoryDonors(totalStarCount = 25)))
            calls.liveStoryTopDonors(CALL).values().first { it?.totalStarCount == 25L }
            tdLib.sendUpdate(client, UpdateGroupCallVerificationState(CALL, generation = 2, emojis = ["🐱"]))
            calls.groupCallVerificationState(CALL).first { it == GroupCallVerificationState(2, ["🐱"]) }
            tdLib.sendUpdate(client, UpdateNewGroupCallPaidReaction(CALL, MessageSenderUser(4), starCount = 3))

            val reaction = GroupCallPaidReaction(CALL, MessageSenderUser(4), 3)
            reactions.first { it == listOf(reaction) }
            calls.acknowledgeGroupCallPaidReaction(reaction)
            reactions.first { it?.isEmpty() == true }
        }
    }

    private fun ids(participants: List<GroupCallParticipant>?) =
        participants?.map { (it.participantId as MessageSenderUser).userId }

    private fun participant(
        userId: Long,
        order: String,
    ) = GroupCallParticipant(participantId = MessageSenderUser(userId), order = order)

    private fun message(id: Int) =
        GroupCallMessage(messageId = id, senderId = MessageSenderUser(2), text = FormattedText("hi"))

    private companion object {
        const val CALL = 11
    }
}
