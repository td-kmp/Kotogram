package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.calls.GroupCallVerificationState
import io.xbot.tdlib.api.GroupCall
import io.xbot.tdlib.api.GroupCallMessage
import io.xbot.tdlib.api.GroupCallMessageLevel
import io.xbot.tdlib.api.GroupCallParticipant
import io.xbot.tdlib.api.LiveStoryDonors
import io.xbot.tdlib.api.MessageSender
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal class GroupCallsState(
    val calls: PersistentMap<Int, GroupCall> = persistentMapOf(),
    val participants: PersistentMap<Int, PersistentMap<MessageSender, GroupCallParticipant>> = persistentMapOf(),
    val participantUserIds: PersistentMap<Int, List<Long>> = persistentMapOf(),
    val verificationStates: PersistentMap<Int, GroupCallVerificationState> = persistentMapOf(),
    val messages: PersistentMap<Int, List<GroupCallMessage>> = persistentMapOf(),
    val messageLevels: List<GroupCallMessageLevel> = [],
    val topDonors: PersistentMap<Int, LiveStoryDonors> = persistentMapOf(),
) {
    @Suppress("LongParameterList")
    fun copy(
        calls: PersistentMap<Int, GroupCall> = this.calls,
        participants: PersistentMap<Int, PersistentMap<MessageSender, GroupCallParticipant>> = this.participants,
        participantUserIds: PersistentMap<Int, List<Long>> = this.participantUserIds,
        verificationStates: PersistentMap<Int, GroupCallVerificationState> = this.verificationStates,
        messages: PersistentMap<Int, List<GroupCallMessage>> = this.messages,
        messageLevels: List<GroupCallMessageLevel> = this.messageLevels,
        topDonors: PersistentMap<Int, LiveStoryDonors> = this.topDonors,
    ) = GroupCallsState(calls, participants, participantUserIds, verificationStates, messages, messageLevels, topDonors)
}
