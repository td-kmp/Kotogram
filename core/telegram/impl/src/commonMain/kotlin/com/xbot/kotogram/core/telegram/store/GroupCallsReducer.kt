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
internal object GroupCallsReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        val calls = state.groupCalls
        val reduced = when (update) {
            is UpdateGroupCall -> calls.copy(calls = calls.calls.putting(update.groupCall.id, update.groupCall))

            is UpdateGroupCallParticipant -> calls.withParticipant(update.groupCallId, update.participant)

            is UpdateGroupCallParticipants -> calls.copy(
                participantUserIds = calls.participantUserIds.putting(update.groupCallId, update.participantUserIds),
            )

            is UpdateGroupCallVerificationState -> calls.copy(
                verificationStates = calls.verificationStates.putting(
                    update.groupCallId,
                    GroupCallVerificationState(update.generation, update.emojis),
                ),
            )

            is UpdateNewGroupCallMessage -> calls.withMessages(update.groupCallId) { messages ->
                messages.filter { it.messageId != update.message.messageId } + update.message
            }

            is UpdateGroupCallMessagesDeleted -> calls.withMessages(update.groupCallId) { messages ->
                messages.filter { it.messageId !in update.messageIds }
            }

            is UpdateGroupCallMessageSendFailed -> calls.withMessages(update.groupCallId) { messages ->
                messages.filter { it.messageId != update.messageId }
            }

            is UpdateGroupCallMessageLevels -> calls.copy(messageLevels = update.levels)

            is UpdateLiveStoryTopDonors -> calls.copy(
                topDonors = calls.topDonors.putting(update.groupCallId, update.donors),
            )

            else -> calls
        }
        return if (reduced === calls) state else state.copy(groupCalls = reduced)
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
