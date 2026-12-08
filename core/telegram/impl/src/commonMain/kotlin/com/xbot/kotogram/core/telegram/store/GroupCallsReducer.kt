package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.calls.GroupCallVerificationState
import io.xbot.tdlib.api.GroupCallMessage
import io.xbot.tdlib.api.GroupCallParticipant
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
import kotlinx.collections.immutable.persistentMapOf

// Adapted from TelegramCore's GroupCallParticipantsContext: the call, its participants and messages follow TDLib.
internal fun AccountState.reduceGroupCalls(action: Any): AccountState {
    val reduced = groupCalls.reduce(action)
    return if (reduced === groupCalls) this else copy(groupCalls = reduced)
}

@Suppress("CyclomaticComplexMethod")
private fun GroupCallsState.reduce(action: Any): GroupCallsState = when (action) {
    // Workaround: TDLib answers getGroupCall and getLiveStoryTopDonors without an update, so an answer is kept unless one came.
    is GroupCallsAction.CallLoaded -> action.let {
        if (it.groupCallId in
            calls
        ) this else copy(calls = calls.putting(it.groupCallId, it.call))
    }

    is GroupCallsAction.TopDonorsLoaded -> action.let {
        if (it.groupCallId in topDonors) this else copy(topDonors = topDonors.putting(it.groupCallId, it.donors))
    }

    is UpdateGroupCall -> action.let { copy(calls = calls.putting(it.groupCall.id, it.groupCall)) }

    is UpdateGroupCallParticipant -> action.let { withParticipant(it.groupCallId, it.participant) }

    is UpdateGroupCallParticipants -> action.let { update ->
        copy(
            participantUserIds = participantUserIds.putting(update.groupCallId, update.participantUserIds),
        )
    }

    is UpdateGroupCallVerificationState -> action.let { update ->
        copy(
            verificationStates = verificationStates.putting(
                update.groupCallId,
                GroupCallVerificationState(update.generation, update.emojis),
            ),
        )
    }

    is UpdateNewGroupCallMessage -> action.let { update ->
        withMessages(update.groupCallId) { messages ->
            messages.filter { it.messageId != update.message.messageId } + update.message
        }
    }

    is UpdateGroupCallMessagesDeleted -> action.let { update ->
        withMessages(update.groupCallId) { messages ->
            messages.filter { it.messageId !in update.messageIds }
        }
    }

    is UpdateGroupCallMessageSendFailed -> action.let { update ->
        withMessages(update.groupCallId) { messages ->
            messages.filter { it.messageId != update.messageId }
        }
    }

    is UpdateGroupCallMessageLevels -> action.let { copy(messageLevels = it.levels) }

    is UpdateLiveStoryTopDonors -> action.let { update ->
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
