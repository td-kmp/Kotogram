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
internal object GroupCallsReducer : SliceReducer<GroupCallsState>(
    AccountState::groupCalls,
    { state, groupCalls -> state.copy(groupCalls = groupCalls) },
) {
    override fun reduce(
        slice: GroupCallsState,
        update: Update,
    ): GroupCallsState = when (update) {
        is UpdateGroupCall -> slice.copy(calls = slice.calls.putting(update.groupCall.id, update.groupCall))

        is UpdateGroupCallParticipant -> slice.withParticipant(update.groupCallId, update.participant)

        is UpdateGroupCallParticipants -> slice.copy(
            participantUserIds = slice.participantUserIds.putting(update.groupCallId, update.participantUserIds),
        )

        is UpdateGroupCallVerificationState -> slice.copy(
            verificationStates = slice.verificationStates.putting(
                update.groupCallId,
                GroupCallVerificationState(update.generation, update.emojis),
            ),
        )

        is UpdateNewGroupCallMessage -> slice.withMessages(update.groupCallId) { messages ->
            messages.filter { it.messageId != update.message.messageId } + update.message
        }

        is UpdateGroupCallMessagesDeleted -> slice.withMessages(update.groupCallId) { messages ->
            messages.filter { it.messageId !in update.messageIds }
        }

        is UpdateGroupCallMessageSendFailed -> slice.withMessages(update.groupCallId) { messages ->
            messages.filter { it.messageId != update.messageId }
        }

        is UpdateGroupCallMessageLevels -> slice.copy(messageLevels = update.levels)

        is UpdateLiveStoryTopDonors -> slice.copy(
            topDonors = slice.topDonors.putting(update.groupCallId, update.donors),
        )

        else -> slice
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
}
