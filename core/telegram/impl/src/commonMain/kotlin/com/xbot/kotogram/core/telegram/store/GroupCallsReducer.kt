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
internal val GroupCallsReducer = reducer(AccountState::groupCalls, { copy(groupCalls = it) }) {
    // Workaround: TDLib answers getGroupCall and getLiveStoryTopDonors without an update, so an answer is kept unless one came.
    on<GroupCallsAction.CallLoaded> {
        if (it.groupCallId in
            calls
        ) this else copy(calls = calls.putting(it.groupCallId, it.call))
    }

    on<GroupCallsAction.TopDonorsLoaded> {
        if (it.groupCallId in topDonors) this else copy(topDonors = topDonors.putting(it.groupCallId, it.donors))
    }

    on<UpdateGroupCall> { copy(calls = calls.putting(it.groupCall.id, it.groupCall)) }

    on<UpdateGroupCallParticipant> { withParticipant(it.groupCallId, it.participant) }

    on<UpdateGroupCallParticipants> { update ->
        copy(
            participantUserIds = participantUserIds.putting(update.groupCallId, update.participantUserIds),
        )
    }

    on<UpdateGroupCallVerificationState> { update ->
        copy(
            verificationStates = verificationStates.putting(
                update.groupCallId,
                GroupCallVerificationState(update.generation, update.emojis),
            ),
        )
    }

    on<UpdateNewGroupCallMessage> { update ->
        withMessages(update.groupCallId) { messages ->
            messages.filter { it.messageId != update.message.messageId } + update.message
        }
    }

    on<UpdateGroupCallMessagesDeleted> { update ->
        withMessages(update.groupCallId) { messages ->
            messages.filter { it.messageId !in update.messageIds }
        }
    }

    on<UpdateGroupCallMessageSendFailed> { update ->
        withMessages(update.groupCallId) { messages ->
            messages.filter { it.messageId != update.messageId }
        }
    }

    on<UpdateGroupCallMessageLevels> { copy(messageLevels = it.levels) }

    on<UpdateLiveStoryTopDonors> { update ->
        copy(
            topDonors = topDonors.putting(update.groupCallId, update.donors),
        )
    }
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
