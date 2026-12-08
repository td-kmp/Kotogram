package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.calls.GroupCallPaidReaction
import com.xbot.kotogram.core.telegram.calls.GroupCallVerificationState
import io.xbot.tdlib.api.GroupCall
import io.xbot.tdlib.api.GroupCallMessage
import io.xbot.tdlib.api.GroupCallParticipant
import io.xbot.tdlib.api.LiveStoryDonors
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateGroupCall
import io.xbot.tdlib.api.UpdateGroupCallMessageLevels
import io.xbot.tdlib.api.UpdateGroupCallMessageSendFailed
import io.xbot.tdlib.api.UpdateGroupCallMessagesDeleted
import io.xbot.tdlib.api.UpdateGroupCallParticipant
import io.xbot.tdlib.api.UpdateGroupCallParticipants
import io.xbot.tdlib.api.UpdateGroupCallVerificationState
import io.xbot.tdlib.api.UpdateLiveStoryTopDonors
import io.xbot.tdlib.api.UpdateNewGroupCallMessage
import io.xbot.tdlib.api.UpdateNewGroupCallPaidReaction
import kotlinx.collections.immutable.persistentMapOf

// Adapted from TelegramCore's GroupCallParticipantsContext: the call, its participants and messages follow TDLib.
internal fun AccountState.reduceGroupCalls(update: Update): AccountState {
    val reduced = groupCalls.reduce(update)
    return if (reduced === groupCalls) this else copy(groupCalls = reduced)
}

@Suppress("CyclomaticComplexMethod")
private fun GroupCallsState.reduce(update: Update): GroupCallsState = when (update) {
    // Workaround: no screen may be showing the call, so only the latest reactions wait for one.
    is UpdateNewGroupCallPaidReaction -> {
        val reaction = GroupCallPaidReaction(update.groupCallId, update.senderId, update.starCount)
        val kept = if (paidReactions.size < PAID_REACTIONS_KEPT) paidReactions else paidReactions.removingAt(0)
        copy(paidReactions = kept.adding(reaction))
    }

    is UpdateGroupCall -> update.let { copy(calls = calls.putting(it.groupCall.id, it.groupCall)) }

    is UpdateGroupCallParticipant -> update.let { withParticipant(it.groupCallId, it.participant) }

    is UpdateGroupCallParticipants -> {
        copy(
            participantUserIds = participantUserIds.putting(update.groupCallId, update.participantUserIds),
        )
    }

    is UpdateGroupCallVerificationState -> {
        copy(
            verificationStates = verificationStates.putting(
                update.groupCallId,
                GroupCallVerificationState(update.generation, update.emojis),
            ),
        )
    }

    is UpdateNewGroupCallMessage -> {
        withMessages(update.groupCallId) { messages ->
            messages.filter { it.messageId != update.message.messageId } + update.message
        }
    }

    is UpdateGroupCallMessagesDeleted -> {
        withMessages(update.groupCallId) { messages ->
            messages.filter { it.messageId !in update.messageIds }
        }
    }

    is UpdateGroupCallMessageSendFailed -> {
        withMessages(update.groupCallId) { messages ->
            messages.filter { it.messageId != update.messageId }
        }
    }

    is UpdateGroupCallMessageLevels -> update.let { copy(messageLevels = it.levels) }

    is UpdateLiveStoryTopDonors -> {
        copy(
            topDonors = topDonors.putting(update.groupCallId, update.donors),
        )
    }

    else -> this
}

// Copied from TDLib's groupCallParticipant.order: an empty order takes the participant out of the list.
private fun GroupCallsState.withParticipant(
    groupCallId: Int,
    participant: GroupCallParticipant,
): GroupCallsState {
    val all = participants[groupCallId] ?: persistentMapOf()
    val changed = if (participant.order.isEmpty()) {
        all.removing(participant.participantId)
    } else {
        all.putting(participant.participantId, participant)
    }
    return copy(participants = participants.putting(groupCallId, changed))
}

private fun GroupCallsState.withMessages(
    groupCallId: Int,
    transform: (List<GroupCallMessage>) -> List<GroupCallMessage>,
): GroupCallsState = copy(messages = messages.putting(groupCallId, transform(messages[groupCallId].orEmpty())))

// Workaround: TDLib answers getGroupCall and getLiveStoryTopDonors without an update, so an answer is kept unless one came.
internal fun GroupCallsState.fillingGroupCall(
    groupCallId: Int,
    call: GroupCall,
): GroupCallsState = if (groupCallId in
    calls
) this else copy(calls = calls.putting(groupCallId, call))

internal fun GroupCallsState.fillingTopDonors(
    groupCallId: Int,
    donors: LiveStoryDonors,
): GroupCallsState = if (groupCallId in topDonors) this else copy(topDonors = topDonors.putting(groupCallId, donors))

internal fun GroupCallsState.acknowledgingPaidReaction(reaction: GroupCallPaidReaction): GroupCallsState =
    if (reaction in paidReactions) copy(paidReactions = paidReactions.removing(reaction)) else this

private const val PAID_REACTIONS_KEPT = 64
